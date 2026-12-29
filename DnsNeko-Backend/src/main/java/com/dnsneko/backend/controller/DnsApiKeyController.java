package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DnsApiStatusRequest;
import com.dnsneko.backend.dto.DnsApiTestRequest;
import com.dnsneko.backend.service.DnsApiKeyService;
import com.dnsneko.backend.vo.DnsApiKeyVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/dns-api")
@RequiredArgsConstructor
public class DnsApiKeyController {

    private final DnsApiKeyService dnsApiKeyService;

    @GetMapping("/status")
    public Result<DnsApiKeyVO> getStatus(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(dnsApiKeyService.getStatus(userId));
    }

    @PostMapping("/generate")
    public Result<DnsApiKeyVO> generate(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(dnsApiKeyService.generate(userId));
    }

    @PostMapping("/enabled")
    public Result<DnsApiKeyVO> updateEnabled(@RequestBody @Valid DnsApiStatusRequest requestBody, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(dnsApiKeyService.updateEnabled(userId, requestBody.getEnabled()));
    }

    @PostMapping("/test")
    public Result<Boolean> test(@RequestBody @Valid DnsApiTestRequest requestBody) {
        return Result.success(dnsApiKeyService.testKey(requestBody.getUsername(), requestBody.getApiKey()));
    }
}
