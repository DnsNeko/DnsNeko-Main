package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.AdminDashboardService;
import com.dnsneko.backend.vo.AdminDashboardOverviewVO;
import com.dnsneko.backend.vo.AdminDashboardStatsVO;
import com.dnsneko.backend.vo.AdminStatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 后台仪表盘控制器
 */
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/stats")
    public Result<AdminDashboardStatsVO> getStats() {
        return Result.success(adminDashboardService.getStats());
    }

    @GetMapping("/overview")
    public Result<AdminDashboardOverviewVO> getOverview() {
        return Result.success(adminDashboardService.getOverview());
    }

    @GetMapping("/statistics")
    public Result<AdminStatisticsVO> getStatistics() {
        return Result.success(adminDashboardService.getStatistics());
    }

    @PostMapping("/geo/refresh")
    public Result<Map<String, Long>> triggerRefresh() {
        return Result.success(Map.of("taskId", adminDashboardService.triggerGeoRefresh()));
    }
}
