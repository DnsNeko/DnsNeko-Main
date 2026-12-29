package com.dnsneko.backend.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * 数据库初始化器
 * 用于初始化基础数据
 */
@Slf4j
@Component
@Order(Integer.MIN_VALUE + 10)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    @Value("${spring.datasource.url}")
    private String datasourceUrl;
    
    @Value("${spring.datasource.username}")
    private String username;
    
    @Value("${spring.datasource.password}")
    private String password;

    @Override
    public void run(String... args) throws Exception {
        log.info("[init] 开始检查数据库初始化状态...");

        // 从数据源URL中提取数据库名和服务器地址
        String dbName = extractDatabaseName(datasourceUrl);
        if (dbName == null) {
            log.warn("[init] 无法从数据源URL提取数据库名，跳过初始化检查");
            return;
        }
        
        String serverUrl = getServerUrl(datasourceUrl);
        if (serverUrl == null) {
            log.warn("[init] 无法从数据源URL提取服务器地址，跳过初始化检查");
            return;
        }

        // 使用不指定数据库的URL连接到MySQL服务器
        try (Connection conn = java.sql.DriverManager.getConnection(serverUrl, username, password)) {
            log.info("[init] 数据库初始化检查连接成功，目标数据库: {}", dbName);
            // 检查数据库是否存在
            if (!databaseExists(conn, dbName)) {
                log.info("[init] 数据库 {} 不存在，开始执行初始化SQL脚本...", dbName);
                executeInitSql(conn);
                log.info("[init] 数据库初始化完成");
            } else {
                log.info("[init] 数据库 {} 存在，跳过初始化", dbName);
            }
            log.info("[init] 数据库状态检查完成");
        } catch (Exception e) {
            log.error("[init] 数据库状态检查失败", e);
            throw e;
        }
    }

    /**
     * 从JDBC URL中提取数据库名
     */
    private String extractDatabaseName(String jdbcUrl) {
        try {
            // JDBC URL 格式: jdbc:mysql://host:port/database?params
            // 找到 "://" 之后的第一个 "/"
            int protocolEnd = jdbcUrl.indexOf("://");
            if (protocolEnd == -1) return null;
            
            int dbNameStart = jdbcUrl.indexOf('/', protocolEnd + 3);
            if (dbNameStart == -1) return null;
            
            // 从 "/" 后开始，到 "?" 或字符串结束
            int questionMark = jdbcUrl.indexOf('?', dbNameStart);
            if (questionMark == -1) {
                return jdbcUrl.substring(dbNameStart + 1);
            } else {
                return jdbcUrl.substring(dbNameStart + 1, questionMark);
            }
        } catch (Exception e) {
            log.error("[init] 提取数据库名失败", e);
            return null;
        }
    }
    
    /**
     * 从JDBC URL中提取服务器地址（不含数据库名）
     */
    private String getServerUrl(String jdbcUrl) {
        try {
            // JDBC URL 格式: jdbc:mysql://host:port/database?params
            // 提取到端口号为止: jdbc:mysql://host:port
            int protocolEnd = jdbcUrl.indexOf("://");
            if (protocolEnd == -1) return null;
            
            int dbNameStart = jdbcUrl.indexOf('/', protocolEnd + 3);
            if (dbNameStart == -1) return null;
            
            // 提取参数部分
            int questionMark = jdbcUrl.indexOf('?');
            String params = "";
            if (questionMark != -1) {
                params = jdbcUrl.substring(questionMark);
            }
            
            // 返回不含数据库名的URL
            return jdbcUrl.substring(0, dbNameStart) + "/" + params;
        } catch (Exception e) {
            log.error("[init] 提取服务器URL失败", e);
            return null;
        }
    }

    /**
     * 检查数据库是否存在
     */
    private boolean databaseExists(Connection conn, String dbName) throws Exception {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = ?")) {
            stmt.setString(1, dbName);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * 执行初始化SQL脚本
     */
    private void executeInitSql(Connection conn) throws Exception {
        ClassPathResource resource = new ClassPathResource("init.sql");

        if (!resource.exists()) {
            log.error("[init] 初始化SQL文件不存在: init.sql");
            throw new RuntimeException("[init] 初始化SQL文件不存在");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
             Statement stmt = conn.createStatement()) {

            StringBuilder sqlBuilder = new StringBuilder();
            String line;
            boolean firstLine = true;

            while ((line = reader.readLine()) != null) {
                // 移除文件首个字符可能存在的 UTF-8 BOM (\uFEFF)，避免首条 SQL 语法报错
                if (firstLine) {
                    firstLine = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }

                // 跳过注释和空行
                line = line.trim();
                if (line.isEmpty() || line.startsWith("--") || line.startsWith("/*") || line.startsWith("*")) {
                    continue;
                }

                sqlBuilder.append(line).append("\n");

                // 如果遇到分号，执行SQL语句
                if (line.endsWith(";")) {
                    String sql = sqlBuilder.toString().trim();
                    if (!sql.isEmpty()) {
                        try {
                            stmt.execute(sql);
                        } catch (Exception e) {
                            String upper = sql.toUpperCase();
                            // CREATE DATABASE / USE 失败属于致命错误，必须中止初始化，避免静默失败
                            if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                                log.error("[init] 关键初始化语句执行失败: {}", e.getMessage());
                                throw new RuntimeException("[init] 关键初始化语句执行失败: " + e.getMessage(), e);
                            }
                            log.warn("[init] 执行SQL失败（可能是正常情况）: {}", e.getMessage());
                        }
                    }
                    sqlBuilder.setLength(0);
                }
            }

            log.info("[init] 初始化SQL脚本执行完成");
        }
    }
}
