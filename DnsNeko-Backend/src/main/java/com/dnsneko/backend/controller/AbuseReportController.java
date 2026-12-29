package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.AbuseReportEmailCodeRequest;
import com.dnsneko.backend.dto.AbuseReportSubmitRequest;
import com.dnsneko.backend.service.AbuseReportService;
import com.dnsneko.backend.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/abuse-report")
@RequiredArgsConstructor
public class AbuseReportController {

    private final AbuseReportService abuseReportService;

    @PostMapping("/email-code")
    @TurnstileCheck("abuse_report")
    public Result<Void> sendEmailCode(@Valid @RequestBody AbuseReportEmailCodeRequest request, HttpServletRequest httpRequest) {
        abuseReportService.sendEmailCode(request.getEmail(), IpUtil.getClientIp(httpRequest));
        return Result.success();
    }

    @PostMapping("/submit")
    @TurnstileCheck("abuse_report")
    public Result<Void> submit(@Valid @RequestBody AbuseReportSubmitRequest request, HttpServletRequest httpRequest) {
        abuseReportService.submit(request, IpUtil.getClientIp(httpRequest));
        return Result.success();
    }
}
