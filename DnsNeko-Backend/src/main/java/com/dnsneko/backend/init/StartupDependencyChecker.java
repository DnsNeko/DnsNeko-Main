package com.dnsneko.backend.init;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

@Slf4j
@Component
@Order(Integer.MIN_VALUE)
public class StartupDependencyChecker implements ApplicationRunner {

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${spring.datasource.driver-class-name:com.mysql.cj.jdbc.Driver}")
    private String driverClassName;

    @Value("${spring.data.redis.host:127.0.0.1}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    private final RedisConnectionFactory redisConnectionFactory;

    public StartupDependencyChecker(RedisConnectionFactory redisConnectionFactory) {
        this.redisConnectionFactory = redisConnectionFactory;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("[Boot] 开始执行启动依赖检查...");
        checkMysqlConnection();
        checkRedisConnection();
        log.info("[Boot] 启动依赖检查通过");
    }

    private void checkMysqlConnection() throws Exception {
        String dbName = extractDatabaseName(datasourceUrl);
        String serverUrl = getServerUrl(datasourceUrl);

        if (!StringUtils.hasText(serverUrl)) {
            throw new IllegalStateException("[Boot] MySQL 检查失败：无法从 spring.datasource.url 解析服务器地址，请检查配置格式");
        }

        Class.forName(driverClassName);
        log.info("[Boot] 检查 MySQL 连接: url={}, username={}, database={}", serverUrl, datasourceUsername, dbName);

        try (Connection connection = DriverManager.getConnection(serverUrl, datasourceUsername, datasourcePassword)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SELECT 1");
            }

            if (StringUtils.hasText(dbName) && databaseExists(connection, dbName)) {
                log.info("[Boot] MySQL 连接正常，数据库 {} 已存在", dbName);
            } else if (StringUtils.hasText(dbName)) {
                log.warn("[Boot] MySQL 连接正常，但数据库 {} 不存在，将由初始化流程继续处理", dbName);
            } else {
                log.info("[Boot] MySQL 连接正常");
            }
        } catch (Exception e) {
            throw new IllegalStateException("[Boot] MySQL 连接检查失败，请确认数据库地址、账号、密码及服务状态。datasource=" + datasourceUrl + "，原因：" + e.getMessage(), e);
        }
    }

    private void checkRedisConnection() {
        log.info("[Boot] 检查 Redis 连接: {}:{}", redisHost, redisPort);

        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            String pong = connection.ping();
            if (!"PONG".equalsIgnoreCase(pong)) {
                throw new IllegalStateException("[Boot] Redis PING 返回异常: " + pong);
            }
            log.info("[Boot] Redis 连接正常");
        } catch (Exception e) {
            throw new IllegalStateException("[Boot] Redis 连接检查失败，请确认 Redis 地址、端口、认证信息及服务状态。redis=" + redisHost + ":" + redisPort + "，原因：" + e.getMessage(), e);
        }
    }

    private boolean databaseExists(Connection conn, String dbName) throws Exception {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = ?")) {
            stmt.setString(1, dbName);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String extractDatabaseName(String jdbcUrl) {
        if (!StringUtils.hasText(jdbcUrl)) {
            return null;
        }
        int protocolEnd = jdbcUrl.indexOf("://");
        if (protocolEnd == -1) {
            return null;
        }

        int dbNameStart = jdbcUrl.indexOf('/', protocolEnd + 3);
        if (dbNameStart == -1 || dbNameStart + 1 >= jdbcUrl.length()) {
            return null;
        }

        int questionMark = jdbcUrl.indexOf('?', dbNameStart);
        return questionMark == -1 ? jdbcUrl.substring(dbNameStart + 1) : jdbcUrl.substring(dbNameStart + 1, questionMark);
    }

    private String getServerUrl(String jdbcUrl) {
        if (!StringUtils.hasText(jdbcUrl)) {
            return null;
        }
        int protocolEnd = jdbcUrl.indexOf("://");
        if (protocolEnd == -1) {
            return null;
        }

        int dbNameStart = jdbcUrl.indexOf('/', protocolEnd + 3);
        if (dbNameStart == -1) {
            return null;
        }

        int questionMark = jdbcUrl.indexOf('?');
        String params = questionMark != -1 ? jdbcUrl.substring(questionMark) : "";
        return jdbcUrl.substring(0, dbNameStart) + "/" + params;
    }
}
