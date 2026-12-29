package com.dnsneko.backend;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@SpringBootApplication
@MapperScan("com.dnsneko.backend.mapper")
@EnableAsync
@EnableScheduling
public class DnsNekoBackendApplication {

    private static final long START_TIME = System.currentTimeMillis();

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(DnsNekoBackendApplication.class);
        configureExternalConfigLocation(application);
        log.info("[Boot] DnsNeko-Backend 正在启动...");
        application.addListeners((ApplicationListener<org.springframework.boot.context.event.ApplicationReadyEvent>) event ->
                log.info("[Boot] DnsNeko-Backend 启动完成，耗时 {} ms", System.currentTimeMillis() - START_TIME));
        application.addListeners((ApplicationListener<org.springframework.boot.context.event.ApplicationFailedEvent>) event ->
                log.error("[Boot] DnsNeko-Backend 启动失败，耗时 {} ms，原因: {}",
                        System.currentTimeMillis() - START_TIME,
                        event.getException() == null ? "未知异常" : event.getException().getMessage(),
                        event.getException()));
        application.run(args);
    }

    private static void configureExternalConfigLocation(SpringApplication application) {
        try {
            Path currentPath = Paths.get(DnsNekoBackendApplication.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path jarDirectory = currentPath.toFile().isFile() ? currentPath.getParent() : currentPath;
            if (jarDirectory == null) {
                return;
            }

            String jarDirLocation = toSpringFileLocation(jarDirectory);
            String configDirLocation = toSpringFileLocation(jarDirectory.resolve("config"));
            String additionalLocation = String.join(",",
                    "optional:" + jarDirLocation,
                    "optional:" + configDirLocation);

            Map<String, Object> defaultProperties = new HashMap<>();
            defaultProperties.put("spring.config.additional-location", additionalLocation);
            application.setDefaultProperties(defaultProperties);

            log.info("[Boot] 外部配置目录: {}, {}", jarDirLocation, configDirLocation);
        } catch (Exception e) {
            log.warn("[Boot] 解析外部配置目录失败，将继续使用默认配置。原因: {}", e.getMessage());
        }
    }

    private static String toSpringFileLocation(Path path) {
        String normalizedPath = path.toAbsolutePath().normalize().toUri().toString();
        return normalizedPath.endsWith("/") ? normalizedPath : normalizedPath + "/";
    }

}
