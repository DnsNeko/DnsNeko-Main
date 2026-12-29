package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.AbuseReportService;
import com.dnsneko.backend.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 公共接口控制器 (无须登录)
 */
@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class CommonController {

    private final AbuseReportService abuseReportService;
    private final SystemConfigService systemConfigService;

    /**
     * 获取公开系统配置
     */
    @GetMapping("/config")
    public Result<Map<String, String>> getPublicConfig() {
        Map<String, String> config = new HashMap<>(systemConfigService.getPublicConfigs());
        config.putAll(abuseReportService.buildPublicStatus());
        return Result.success(config);
    }
}
