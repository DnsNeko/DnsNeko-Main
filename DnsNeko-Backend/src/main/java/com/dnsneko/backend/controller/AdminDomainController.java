package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.AdminAddDomainRequest;
import com.dnsneko.backend.dto.AdminSubdomainTransferExecuteRequest;
import com.dnsneko.backend.dto.AdminSubdomainTransferPreviewRequest;
import com.dnsneko.backend.dto.DomainAuditRequest;
import com.dnsneko.backend.dto.DomainRenewRequest;
import com.dnsneko.backend.dto.DomainStatusRequest;
import com.dnsneko.backend.service.AdminDomainService;
import com.dnsneko.backend.vo.AdminSubdomainTransferPreviewVO;
import com.dnsneko.backend.vo.AdminSubdomainVO;
import com.dnsneko.backend.vo.DomainAuditVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台域名管理控制器
 */
@RestController
@RequestMapping("/api/admin/domain")
@RequiredArgsConstructor
public class AdminDomainController {

    private final AdminDomainService adminDomainService;

    /**
     * 获取待审核列表
     */
    @GetMapping("/audit/list")
    public Result<IPage<DomainAuditVO>> getPendingAudits(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminDomainService.getPendingAudits(page, size, keyword));
    }

    /**
     * 审核域名
     */
    @PostMapping("/audit/{id}")
    public Result<Void> auditDomain(
            @PathVariable Long id,
            @RequestBody @Valid DomainAuditRequest request,
            HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId"); // Admin ID stored in userId attr
        adminDomainService.auditDomain(adminId, id, request);
        return Result.success();
    }

    /**
     * 获取所有子域名列表
     */
    @GetMapping("/list")
    public Result<IPage<AdminSubdomainVO>> getSubdomainList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer remainingDaysMin,
            @RequestParam(required = false) Integer remainingDaysMax) {
        return Result.success(adminDomainService.getSubdomainList(page, size, keyword, status, remainingDaysMin, remainingDaysMax));
    }

    /**
     * 更新子域名状态
     */
    @PostMapping("/status/{id}")
    public Result<Void> updateSubdomainStatus(
            @PathVariable Long id,
            @RequestBody @Valid DomainStatusRequest request) {
        adminDomainService.updateSubdomainStatus(id, request);
        return Result.success();
    }

    /**
     * 后台续期子域名
     */
    @PostMapping("/renew/{id}")
    public Result<Void> renewSubdomain(
            @PathVariable Long id,
            @RequestBody @Valid DomainRenewRequest request) {
        adminDomainService.renewSubdomain(id, request.getYears());
        return Result.success();
    }

    /**
     * 获取子域名详情
     */
    @GetMapping("/{id}")
    public Result<AdminSubdomainVO> getSubdomainDetail(@PathVariable Long id) {
        return Result.success(adminDomainService.getSubdomainDetail(id));
    }

    /**
     * 检查域名是否被注册
     */
    @GetMapping("/check")
    public Result<Boolean> checkDomainRegistered(
            @RequestParam Long rootDomainId,
            @RequestParam String prefix) {
        return Result.success(adminDomainService.checkDomainRegistered(rootDomainId, prefix));
    }

    /**
     * 后台手动添加域名
     */
    @PostMapping("/add")
    public Result<Void> addDomain(@RequestBody @Valid AdminAddDomainRequest request) {
        adminDomainService.addDomain(request);
        return Result.success();
    }

    /**
     * 后台预览子域名转移
     */
    @PostMapping("/transfer/preview")
    public Result<AdminSubdomainTransferPreviewVO> previewSubdomainTransfer(
            @RequestBody @Valid AdminSubdomainTransferPreviewRequest request) {
        return Result.success(adminDomainService.previewSubdomainTransfer(request));
    }

    /**
     * 后台执行子域名转移
     */
    @PostMapping("/transfer/execute")
    public Result<Void> executeSubdomainTransfer(
            @RequestBody @Valid AdminSubdomainTransferExecuteRequest request) {
        adminDomainService.executeSubdomainTransfer(request);
        return Result.success();
    }
}
