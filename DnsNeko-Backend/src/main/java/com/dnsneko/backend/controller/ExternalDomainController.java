package com.dnsneko.backend.controller;

import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.ExternalDomainAddRequest;
import com.dnsneko.backend.dto.ExternalDomainDeleteRequest;
import com.dnsneko.backend.dto.ExternalDomainDnssecToggleRequest;
import com.dnsneko.backend.service.ExternalDomainDnssecService;
import com.dnsneko.backend.service.ExternalDomainService;
import com.dnsneko.backend.vo.ExternalDomainAddPreviewVO;
import com.dnsneko.backend.vo.ExternalDomainDetailVO;
import com.dnsneko.backend.vo.ExternalDomainDnssecVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/external-domain")
@RequiredArgsConstructor
public class ExternalDomainController {

    private final ExternalDomainService externalDomainService;
    private final ExternalDomainDnssecService externalDomainDnssecService;

    @GetMapping("/recovery-preview")
    public Result<ExternalDomainAddPreviewVO> recoveryPreview(@RequestParam String domain, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(externalDomainService.getRecoveryPreview(userId, domain));
    }

    @PostMapping("/add")
    @AccountRateLimit(key = "external-domain:add", limit = 10, windowSeconds = 60, errorCode = "RATE_EXTERNAL_DOMAIN_ADD", message = "外部域名添加过于频繁，请稍后再试")
    public Result<Void> add(@RequestBody @Valid ExternalDomainAddRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        externalDomainService.addDomain(userId, request);
        return Result.success();
    }

    @PostMapping("/recover")
    public Result<Void> recover(@RequestBody @Valid ExternalDomainAddRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        externalDomainService.recoverDomain(userId, request);
        return Result.success();
    }

    @PostMapping("/verify-recovery")
    public Result<Void> verifyRecovery(@RequestBody @Valid ExternalDomainAddRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        externalDomainService.verifyRecovery(userId, request);
        return Result.success();
    }

    @GetMapping("/detail/{id}")
    public Result<ExternalDomainDetailVO> detail(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(externalDomainService.getDetail(userId, id));
    }

    @PostMapping("/refresh-ns/{id}")
    public Result<Void> refreshNs(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        externalDomainService.refreshNsStatus(userId, id);
        return Result.success();
    }

    @PostMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id, @RequestBody @Valid ExternalDomainDeleteRequest request,
                               HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        externalDomainService.deleteDomain(userId, id, request.getConfirmDomain());
        return Result.success();
    }

    @GetMapping("/dnssec/{id}")
    public Result<ExternalDomainDnssecVO> getDnssec(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(externalDomainDnssecService.getDnssecStatus(userId, id));
    }

    @PostMapping("/dnssec/{id}")
    public Result<ExternalDomainDnssecVO> toggleDnssec(@PathVariable Long id,
                                                         @RequestBody @Valid ExternalDomainDnssecToggleRequest request,
                                                         HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(externalDomainDnssecService.toggleDnssec(userId, id, Boolean.TRUE.equals(request.getEnabled())));
    }
}
