package com.dnsneko.backend.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;

/**
 * 数据源配置
 * 配置为懒加载，避免在数据库初始化前连接失败
 */
@Configuration
public class DataSourceConfig {

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Value("${spring.datasource.driver-class-name}")
    private String driverClassName;

    @Bean
    @Lazy
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl == null ? null : jdbcUrl.trim());
        config.setUsername(username == null ? null : username.trim());
        config.setPassword(password == null ? null : password.trim());
        String normalizedDriverClassName = driverClassName == null ? null : driverClassName.trim();
        if (StringUtils.hasText(normalizedDriverClassName)) {
            config.setDriverClassName(normalizedDriverClassName);
        }
        
        // 配置连接池参数
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);
        
        // 关闭启动时的连接测试
        config.setInitializationFailTimeout(-1);
        
        return new HikariDataSource(config);
    }
}
