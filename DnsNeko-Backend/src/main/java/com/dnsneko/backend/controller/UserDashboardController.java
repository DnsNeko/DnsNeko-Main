package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.UserDashboardService;
import com.dnsneko.backend.vo.UserDashboardDnsAnalyticsDomainVO;
import com.dnsneko.backend.vo.UserDashboardDnsAnalyticsVO;
import com.dnsneko.backend.vo.UserDashboardVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户仪表盘控制器
 */
@RestController
@RequestMapping("/api/user/dashboard")
@RequiredArgsConstructor
public class UserDashboardController {

    private final UserDashboardService userDashboardService;

    /**
     * 获取仪表盘统计数据
     */
    @GetMapping("/stats")
    public Result<UserDashboardVO> getDashboardStats(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(userDashboardService.getDashboardStats(userId));
    }

    @GetMapping("/dns-analytics/domains")
    public Result<List<UserDashboardDnsAnalyticsDomainVO>> getDnsAnalyticsDomains(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(userDashboardService.getDnsAnalyticsDomains(userId));
    }

    @GetMapping("/dns-analytics/{subdomainId}")
    public Result<UserDashboardDnsAnalyticsVO> getDnsAnalytics(@PathVariable Long subdomainId,
                                                               @RequestParam(defaultValue = "7") Integer days,
                                                               HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return Result.success(userDashboardService.getDnsAnalytics(userId, subdomainId, days));
    }
}
