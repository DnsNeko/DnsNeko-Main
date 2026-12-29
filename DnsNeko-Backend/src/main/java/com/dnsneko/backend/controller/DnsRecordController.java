package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.BatchDnsIdsRequest;
import com.dnsneko.backend.dto.BatchDnsLineRequest;
import com.dnsneko.backend.dto.BatchDnsStatusRequest;
import com.dnsneko.backend.dto.BatchDnsTtlRequest;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.dto.DnsStatusRequest;
import com.dnsneko.backend.dto.UpdateDnsRemarkRequest;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.service.DnsRecordService;
import com.dnsneko.backend.service.DsDelegationCheckService;
import com.dnsneko.backend.service.ExternalDnsRecordService;
import com.dnsneko.backend.vo.DnsRecordVO;
import com.dnsneko.backend.vo.DsDelegationCheckVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dns")
@RequiredArgsConstructor
public class DnsRecordController {

    private final DnsRecordService dnsRecordService;
    private final ExternalDnsRecordService externalDnsRecordService;
    private final DsDelegationCheckService dsDelegationCheckService;

    @GetMapping("/list")
    public Result<IPage<DnsRecordVO>> getDnsList(
            @RequestParam Long domainId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String line,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(domainType)) {
            return Result.success(externalDnsRecordService.getDnsList(userId, domainId, page, size, type, line, status, keyword));
        }
        return Result.success(dnsRecordService.getDnsList(userId, domainId, page, size, type, line, status, keyword));
    }

    @PostMapping("/add")
    @AccountRateLimit(key = "dns:add", limit = 30, windowSeconds = 300, errorCode = "RATE_DNS_RECORD", message = "DNS记录操作过于频繁，请稍后再试")
    public Result<Void> addDnsRecord(@RequestBody @Valid DnsRecordRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.addDnsRecord(userId, request);
        } else {
            dnsRecordService.addDnsRecord(userId, request);
        }
        return Result.success();
    }

    @PutMapping("/update/{id}")
    @AccountRateLimit(key = "dns:update", limit = 60, windowSeconds = 300, errorCode = "RATE_DNS_RECORD", message = "DNS记录操作过于频繁，请稍后再试")
    public Result<Void> updateDnsRecord(
            @PathVariable Long id,
            @RequestBody @Valid DnsRecordRequest request,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.updateDnsRecord(userId, id, request);
        } else {
            dnsRecordService.updateDnsRecord(userId, id, request);
        }
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    @AccountRateLimit(key = "dns:delete", limit = 60, windowSeconds = 300, errorCode = "RATE_DNS_RECORD", message = "DNS记录操作过于频繁，请稍后再试")
    public Result<Void> deleteDnsRecord(@PathVariable Long id,
                                        @RequestParam(defaultValue = "internal") String domainType,
                                        HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(domainType)) {
            externalDnsRecordService.deleteDnsRecord(userId, id);
        } else {
            deleteInternalOrFallbackExternal(userId, id);
        }
        return Result.success();
    }

    @PutMapping("/remark/{id}")
    @AccountRateLimit(key = "dns:remark", limit = 60, windowSeconds = 300, errorCode = "RATE_DNS_RECORD", message = "DNS记录操作过于频繁，请稍后再试")
    public Result<Void> updateDnsRemark(
            @PathVariable Long id,
            @RequestBody @Valid UpdateDnsRemarkRequest request,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(domainType)) {
            externalDnsRecordService.updateDnsRemark(userId, id, request);
        } else {
            dnsRecordService.updateDnsRemark(userId, id, request);
        }
        return Result.success();
    }

    @PostMapping("/status/{id}")
    @AccountRateLimit(key = "dns:status", limit = 60, windowSeconds = 300, errorCode = "RATE_DNS_RECORD", message = "DNS记录操作过于频繁，请稍后再试")
    public Result<Void> setDnsStatus(
            @PathVariable Long id,
            @RequestBody @Valid DnsStatusRequest request,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(domainType)) {
            externalDnsRecordService.setDnsStatus(userId, id, request.getStatus());
        } else {
            dnsRecordService.setDnsStatus(userId, id, request.getStatus());
        }
        return Result.success();
    }

    @PostMapping("/batch/status")
    @AccountRateLimit(key = "dns:batch-status", limit = 30, windowSeconds = 300, errorCode = "RATE_DNS_BATCH", message = "DNS批量操作过于频繁，请稍后再试")
    public Result<Void> batchSetDnsStatus(@RequestBody @Valid BatchDnsStatusRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.batchSetDnsStatus(userId, request.getDomainId(), request.getIds(), request.getStatus());
        } else {
            dnsRecordService.batchSetDnsStatus(userId, request.getDomainId(), request.getIds(), request.getStatus());
        }
        return Result.success();
    }

    @PostMapping("/batch/ttl")
    @AccountRateLimit(key = "dns:batch-ttl", limit = 30, windowSeconds = 300, errorCode = "RATE_DNS_BATCH", message = "DNS批量操作过于频繁，请稍后再试")
    public Result<Void> batchUpdateTtl(@RequestBody @Valid BatchDnsTtlRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.batchUpdateTtl(userId, request.getDomainId(), request.getIds(), request.getTtl());
        } else {
            dnsRecordService.batchUpdateTtl(userId, request.getDomainId(), request.getIds(), request.getTtl());
        }
        return Result.success();
    }

    @PostMapping("/batch/line")
    @AccountRateLimit(key = "dns:batch-line", limit = 30, windowSeconds = 300, errorCode = "RATE_DNS_BATCH", message = "DNS批量操作过于频繁，请稍后再试")
    public Result<Void> batchUpdateLine(@RequestBody @Valid BatchDnsLineRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.batchUpdateLine(userId, request.getDomainId(), request.getIds(), request.getLine());
        } else {
            dnsRecordService.batchUpdateLine(userId, request.getDomainId(), request.getIds(), request.getLine());
        }
        return Result.success();
    }

    @PostMapping("/batch/delete")
    @AccountRateLimit(key = "dns:batch-delete", limit = 30, windowSeconds = 300, errorCode = "RATE_DNS_BATCH", message = "DNS批量操作过于频繁，请稍后再试")
    public Result<Void> batchDelete(@RequestBody @Valid BatchDnsIdsRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (isExternal(request.getDomainType())) {
            externalDnsRecordService.batchDeleteDnsRecords(userId, request.getDomainId(), request.getIds());
        } else {
            dnsRecordService.batchDeleteDnsRecords(userId, request.getDomainId(), request.getIds());
        }
        return Result.success();
    }

    @GetMapping("/ds-ns-check")
    public Result<DsDelegationCheckVO> checkDsNsDelegation(
            @RequestParam Long domainId,
            @RequestParam(defaultValue = "internal") String domainType,
            @RequestParam(required = false) String hostRecord,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(dsDelegationCheckService.checkForUser(userId, domainId, domainType, hostRecord));
    }

    private boolean isExternal(String domainType) {
        return "external".equalsIgnoreCase(domainType);
    }

    private void deleteInternalOrFallbackExternal(Long userId, Long id) {
        try {
            dnsRecordService.deleteDnsRecord(userId, id);
        } catch (BusinessException e) {
            if (Integer.valueOf(404).equals(e.getCode())) {
                externalDnsRecordService.deleteDnsRecord(userId, id);
                return;
            }
            throw e;
        }
    }
}
