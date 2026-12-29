package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.EmailTestRequest;
import com.dnsneko.backend.entity.SystemConfig;
import com.dnsneko.backend.service.MailService;
import com.dnsneko.backend.service.SystemConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统配置控制器
 */
@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
public class AdminConfigController {

    private final MailService mailService;
    private final SystemConfigService systemConfigService;

    /**
     * 获取所有配置
     */
    @GetMapping("/list")
    public Result<List<SystemConfig>> getAllConfigs() {
        return Result.success(systemConfigService.getAllConfigs());
    }

    /**
     * 批量更新配置
     */
    @PostMapping("/update")
    public Result<Void> updateConfigs(@RequestBody Map<String, String> configs) {
        systemConfigService.updateConfigs(configs);
        return Result.success();
    }

    /**
     * 发送测试邮件
     */
    @PostMapping("/test-email")
    public Result<String> testEmail(@RequestBody @Valid EmailTestRequest request) {
        return Result.success(mailService.sendTestMail(request));
    }
}
