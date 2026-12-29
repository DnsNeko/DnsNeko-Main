package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.IpRateLimitService;
import com.dnsneko.backend.service.WhoisService;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.WhoisQueryVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公共 Whois 查询接口（无需登录）
 */
@RestController
@RequestMapping("/api/public/whois")
@RequiredArgsConstructor
public class WhoisController {

    private final WhoisService whoisService;
    private final IpRateLimitService ipRateLimitService;

    @GetMapping("/query")
    public Result<WhoisQueryVO> query(@RequestParam("domain") String domain,
                                      HttpServletRequest httpServletRequest) {
        ipRateLimitService.ensureAllowed(
                "whois-query",
                IpUtil.getClientIp(httpServletRequest),
                10,
                60,
                "Whois 查询过于频繁，请稍后再试"
        );
        return Result.success(whoisService.query(domain));
    }
}
