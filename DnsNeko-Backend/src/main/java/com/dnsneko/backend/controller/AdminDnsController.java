package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.dto.UpdateDnsRemarkRequest;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.service.AdminDnsService;
import com.dnsneko.backend.service.AdminExternalDnsService;
import com.dnsneko.backend.service.DsDelegationCheckService;
import com.dnsneko.backend.service.PowerDnsGeoLineCatalog;
import com.dnsneko.backend.vo.DnsRecordVO;
import com.dnsneko.backend.vo.DsDelegationCheckVO;
import com.dnsneko.backend.vo.GeoLineCatalogVO;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/dns")
@RequiredArgsConstructor
public class AdminDnsController {

    private final AdminDnsService adminDnsService;
    private final AdminExternalDnsService adminExternalDnsService;
    private final DsDelegationCheckService dsDelegationCheckService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    private boolean isExternal(String domainType) {
        return "external".equalsIgnoreCase(domainType);
    }

    @GetMapping("/list")
    public Result<IPage<DnsRecordVO>> getDnsList(
            @RequestParam Long domainId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String line,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            return Result.success(adminExternalDnsService.getDnsList(domainId, page, size, type, line, status, keyword));
        }
        return Result.success(adminDnsService.getDnsList(domainId, page, size, type, line, status, keyword));
    }

    @PostMapping("/add")
    public Result<Void> addDnsRecord(@RequestBody @Valid DnsRecordRequest request,
                                     @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.addDnsRecord(request);
        } else {
            adminDnsService.addDnsRecord(request);
        }
        return Result.success();
    }

    @PutMapping("/update/{id}")
    public Result<Void> updateDnsRecord(
            @PathVariable Long id,
            @RequestBody @Valid DnsRecordRequest request,
            @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.updateDnsRecord(id, request);
        } else {
            adminDnsService.updateDnsRecord(id, request);
        }
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteDnsRecord(@PathVariable Long id,
                                        @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.deleteDnsRecord(id);
        } else {
            deleteInternalOrFallbackExternal(id);
        }
        return Result.success();
    }

    @PutMapping("/remark/{id}")
    public Result<Void> updateDnsRemark(
            @PathVariable Long id,
            @RequestBody @Valid UpdateDnsRemarkRequest request,
            @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.updateDnsRemark(id, request);
        } else {
            adminDnsService.updateDnsRemark(id, request);
        }
        return Result.success();
    }

    @PostMapping("/status/{id}")
    public Result<Void> setDnsStatus(
            @PathVariable Long id,
            @RequestBody StatusRequest request,
            @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.setDnsStatus(id, request.getStatus());
        } else {
            adminDnsService.setDnsStatus(id, request.getStatus());
        }
        return Result.success();
    }

    @PostMapping("/batch/status")
    public Result<Void> batchSetDnsStatus(@RequestBody BatchStatusRequest request,
                                        @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.batchSetDnsStatus(request.getDomainId(), request.getIds(), request.getStatus());
        } else {
            adminDnsService.batchSetDnsStatus(request.getDomainId(), request.getIds(), request.getStatus());
        }
        return Result.success();
    }

    @PostMapping("/batch/ttl")
    public Result<Void> batchUpdateTtl(@RequestBody BatchTtlRequest request,
                                       @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.batchUpdateTtl(request.getDomainId(), request.getIds(), request.getTtl());
        } else {
            adminDnsService.batchUpdateTtl(request.getDomainId(), request.getIds(), request.getTtl());
        }
        return Result.success();
    }

    @PostMapping("/batch/line")
    public Result<Void> batchUpdateLine(@RequestBody BatchLineRequest request,
                                        @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.batchUpdateLine(request.getDomainId(), request.getIds(), request.getLine());
        } else {
            adminDnsService.batchUpdateLine(request.getDomainId(), request.getIds(), request.getLine());
        }
        return Result.success();
    }

    @PostMapping("/batch/delete")
    public Result<Void> batchDelete(@RequestBody BatchIdsRequest request,
                                    @RequestParam(required = false, defaultValue = "internal") String domainType) {
        if (isExternal(domainType)) {
            adminExternalDnsService.batchDeleteDnsRecords(request.getDomainId(), request.getIds());
        } else {
            adminDnsService.batchDeleteDnsRecords(request.getDomainId(), request.getIds());
        }
        return Result.success();
    }

    @GetMapping("/geo-lines")
    public Result<GeoLineCatalogVO> getGeoLines() {
        return Result.success(powerDnsGeoLineCatalog.getCatalog());
    }

    @GetMapping("/ds-ns-check")
    public Result<DsDelegationCheckVO> checkDsNsDelegation(
            @RequestParam Long domainId,
            @RequestParam(defaultValue = "internal") String domainType,
            @RequestParam(required = false) String hostRecord) {
        return Result.success(dsDelegationCheckService.checkForAdmin(domainId, domainType, hostRecord));
    }

    @Data
    static class StatusRequest {
        private Integer status;
    }

    @Data
    static class BatchIdsRequest {
        private Long domainId;
        private List<Long> ids;
    }

    @Data
    static class BatchStatusRequest extends BatchIdsRequest {
        private Integer status;
    }

    @Data
    static class BatchTtlRequest extends BatchIdsRequest {
        private Integer ttl;
    }

    @Data
    static class BatchLineRequest extends BatchIdsRequest {
        private String line;
    }

    private void deleteInternalOrFallbackExternal(Long id) {
        try {
            adminDnsService.deleteDnsRecord(id);
        } catch (BusinessException e) {
            if (Integer.valueOf(404).equals(e.getCode())) {
                adminExternalDnsService.deleteDnsRecord(id);
                return;
            }
            throw e;
        }
    }
}
