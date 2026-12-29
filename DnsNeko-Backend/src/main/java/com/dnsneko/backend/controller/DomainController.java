package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DomainApplyRequest;
import com.dnsneko.backend.dto.DomainRenewRequest;
import com.dnsneko.backend.dto.UpdateRemarkRequest;
import com.dnsneko.backend.service.DomainService;
import com.dnsneko.backend.service.ExternalDomainService;
import com.dnsneko.backend.service.ExternalDomainSyncService;
import com.dnsneko.backend.vo.DomainVO;
import com.dnsneko.backend.vo.ExternalDomainDetailVO;
import com.dnsneko.backend.vo.RootDomainVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 域名控制器
 */
@RestController
@RequestMapping("/api/domain")
@RequiredArgsConstructor
public class DomainController {

    private final DomainService domainService;
    private final ExternalDomainService externalDomainService;
    private final ExternalDomainSyncService externalDomainSyncService;

    /**
     * 获取可用根域名列表
     */
    @GetMapping("/roots")
    public Result<List<RootDomainVO>> getRootDomains(@RequestParam(required = false) Integer registerTier) {
        return Result.success(domainService.getRootDomains(registerTier));
    }

    /**
     * 申请域名
     */
    @PostMapping("/apply")
    @AccountRateLimit(key = "domain:apply", limit = 5, windowSeconds = 1800, errorCode = "RATE_DOMAIN_APPLY", message = "域名申请提交过于频繁，请稍后再试")
    @TurnstileCheck("domain_apply")
    public Result<Void> applyDomain(@RequestBody @Valid DomainApplyRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainService.applyDomain(request, userId);
        return Result.success();
    }

    /**
     * 检查域名是否可用
     */
    @PostMapping("/check")
    @AccountRateLimit(key = "domain:check", limit = 30, windowSeconds = 60, errorCode = "RATE_DOMAIN_CHECK", message = "域名检查过于频繁，请稍后再试")
    public Result<Void> checkDomain(@RequestBody @Valid DomainApplyRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainService.checkDomainAvailability(request, userId);
        return Result.success();
    }

    /**
     * 获取用户域名列表
     */
    @GetMapping("/list")
    public Result<IPage<DomainVO>> getUserDomains(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "all") String scope,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(domainService.getUserDomains(userId, page, size, keyword, status, scope));
    }

    /**
     * 续期域名
     */
    @PostMapping("/renew/{id}")
    public Result<Void> renewDomain(@PathVariable Long id, @RequestBody(required = false) @Valid DomainRenewRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        domainService.renewDomain(id, userId, request == null || request.getYears() == null ? null : request.getYears());
        return Result.success();
    }

    /**
     * 获取域名详情
     */
    @GetMapping("/detail/{id}")
    public Result<DomainVO> getDomainDetail(@PathVariable Long id,
                                            @RequestParam(defaultValue = "internal") String domainType,
                                            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if ("external".equalsIgnoreCase(domainType)) {
            ExternalDomainDetailVO external = externalDomainService.getDetail(userId, id);
            DomainVO vo = new DomainVO();
            vo.setId(external.getId());
            vo.setDomain(external.getDomain());
            vo.setStatus(external.getStatus());
            vo.setUserRemark(external.getUserRemark());
            vo.setNotice(external.getNotice());
            vo.setCreateTime(external.getCreateTime());
            vo.setDomainType("external");
            vo.setNsStatus(external.getNsStatus());
            vo.setDnsProvider("powerdns");
            vo.setAllowOperation(1);
            vo.setProviderMinTtl(1);
            vo.setProviderMaxTtl(864000);
            vo.setProviderDefaultTtl(600);
            vo.setProviderCapabilitySnapshot(externalDomainSyncService.buildCapabilityRootDomain().getProviderCapabilitySnapshot());
            return Result.success(vo);
        }
        return Result.success(domainService.getDomainDetail(id, userId));
    }

    /**
     * 更新域名备注
     */
    @PostMapping("/remark/{id}")
    public Result<Void> updateRemark(@PathVariable Long id,
                                     @RequestBody @Valid UpdateRemarkRequest request,
                                     @RequestParam(defaultValue = "internal") String domainType,
                                     HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if ("external".equalsIgnoreCase(domainType)) {
            externalDomainService.updateUserRemark(id, request, userId);
        } else {
            domainService.updateUserRemark(id, request, userId);
        }
        return Result.success();
    }
}
