package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.ContentReviewSettingsUpdateRequest;
import com.dnsneko.backend.service.ContentReviewService;
import com.dnsneko.backend.vo.ContentReviewStatusVO;
import com.dnsneko.backend.vo.ContentScanRecordVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/content-review")
@RequiredArgsConstructor
public class AdminContentReviewController {

    private final ContentReviewService contentReviewService;

    @GetMapping("/status")
    public Result<ContentReviewStatusVO> getStatus(@RequestParam(required = false) LocalDate startDate,
                                                   @RequestParam(required = false) LocalDate endDate) {
        return Result.success(contentReviewService.getStatus(startDate, endDate));
    }

    @GetMapping("/records")
    public Result<IPage<ContentScanRecordVO>> getRecords(@RequestParam(defaultValue = "1") Integer page,
                                                         @RequestParam(defaultValue = "10") Integer size,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) Integer result,
                                                         @RequestParam(required = false) Integer pendingOnly,
                                                         @RequestParam(required = false) LocalDate startDate,
                                                         @RequestParam(required = false) LocalDate endDate) {
        return Result.success(contentReviewService.getRecordPage(page, size, keyword, result, pendingOnly, startDate, endDate));
    }

    @GetMapping("/settings")
    public Result<Map<String, String>> getSettings() {
        return Result.success(contentReviewService.getSettings());
    }

    @PostMapping("/settings")
    public Result<Void> updateSettings(@RequestBody ContentReviewSettingsUpdateRequest request) {
        contentReviewService.updateSettings(request);
        return Result.success();
    }

    @PostMapping("/settings/test-proxy")
    public Result<Map<String, Object>> testProxy(@RequestBody ContentReviewSettingsUpdateRequest request) {
        return Result.success(contentReviewService.testProxyRequest(request));
    }

    @PostMapping("/settings/test-crt")
    public Result<Map<String, Object>> testCrt(@RequestBody ContentReviewSettingsUpdateRequest request) {
        return Result.success(contentReviewService.testCrtRequest(request));
    }

    @PostMapping("/toggle")
    public Result<Void> toggleScanner(@RequestParam Boolean enabled) {
        contentReviewService.setScannerEnabled(Boolean.TRUE.equals(enabled));
        return Result.success();
    }

    @PostMapping("/task/enqueue")
    public Result<Void> enqueueTask(@RequestParam Long subdomainId) {
        contentReviewService.enqueueManualTasksForSubdomain(subdomainId);
        return Result.success();
    }

    @PostMapping("/task/{id}/delete")
    public Result<Void> deleteTask(@PathVariable Long id) {
        contentReviewService.removeTask(id);
        return Result.success();
    }

    @PostMapping("/record/{id}/handle")
    public Result<Void> handleRecord(@PathVariable Long id, HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute("userId");
        contentReviewService.markRecordHandled(id, adminId);
        return Result.success();
    }
}
