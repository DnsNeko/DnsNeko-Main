package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.BatchDnsLineRequest;
import com.dnsneko.backend.dto.BatchDnsTtlRequest;
import com.dnsneko.backend.dto.DnsApiBatchDeleteRequest;
import com.dnsneko.backend.dto.DnsApiBatchStatusRequest;
import com.dnsneko.backend.dto.DnsRecordRequest;
import com.dnsneko.backend.dto.DnsStatusRequest;
import com.dnsneko.backend.service.DnsApiKeyService;
import com.dnsneko.backend.service.DnsApiService;
import com.dnsneko.backend.service.PowerDnsGeoLineCatalog;
import com.dnsneko.backend.vo.DnsApiAuthResult;
import com.dnsneko.backend.vo.DnsApiDomainDetailVO;
import com.dnsneko.backend.vo.DnsApiDomainPageVO;
import com.dnsneko.backend.vo.DnsApiRecordPageVO;
import com.dnsneko.backend.vo.GeoLineCatalogVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dnsneko.backend.exception.BusinessException;

import java.util.Set;

@RestController
@RequestMapping("/api/v1/dns")
@RequiredArgsConstructor
public class DnsApiController {

    private final DnsApiKeyService dnsApiKeyService;
    private final DnsApiService dnsApiService;
    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;
    private final Validator validator;

    @GetMapping("/geo-lines")
    public Result<GeoLineCatalogVO> getGeoLines(HttpServletRequest request) {
        dnsApiKeyService.authenticate(request);
        return Result.success(powerDnsGeoLineCatalog.getCatalog());
    }

    @GetMapping("/domains")
    public Result<DnsApiDomainPageVO> getDomains(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        return Result.success(dnsApiService.getDomains(auth.getUserId(), page, size, keyword, status, domainType));
    }

    @GetMapping("/domains/{domainId}")
    public Result<DnsApiDomainDetailVO> getDomainDetail(
            @PathVariable Long domainId,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        return Result.success(dnsApiService.getDomainDetail(auth.getUserId(), domainId, domainType));
    }

    @GetMapping("/records")
    public Result<DnsApiRecordPageVO> getRecords(
            @RequestParam Long domainId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String line,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        return Result.success(dnsApiService.getRecords(auth.getUserId(), domainId, page, size, type, line, status, keyword, domainType));
    }

    @PostMapping("/records/{domainId}")
    public Result<Void> addRecord(
            @PathVariable Long domainId,
            @RequestBody DnsRecordRequest requestBody,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        requestBody.setDomainId(domainId);
        validateRecordRequest(requestBody);
        dnsApiService.addRecord(auth.getUserId(), domainId, requestBody, domainType);
        return Result.success();
    }

    @PutMapping("/records/{domainId}/{id}")
    public Result<Void> updateRecord(
            @PathVariable Long domainId,
            @PathVariable Long id,
            @RequestBody DnsRecordRequest requestBody,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        requestBody.setDomainId(domainId);
        validateRecordRequest(requestBody);
        dnsApiService.updateRecord(auth.getUserId(), domainId, id, requestBody, domainType);
        return Result.success();
    }

    @DeleteMapping("/records/{domainId}/{id}")
    public Result<Void> deleteRecord(
            @PathVariable Long domainId,
            @PathVariable Long id,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.deleteRecord(auth.getUserId(), domainId, id, domainType);
        return Result.success();
    }

    @PostMapping("/records/{id}/status")
    public Result<Void> setRecordStatus(
            @PathVariable Long id,
            @RequestBody @Valid DnsStatusRequest requestBody,
            @RequestParam(defaultValue = "internal") String domainType,
            HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.setStatus(auth.getUserId(), id, requestBody.getStatus(), domainType);
        return Result.success();
    }

    @PostMapping("/records/batch/status")
    public Result<Void> batchSetStatus(@RequestBody @Valid DnsApiBatchStatusRequest requestBody, HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.batchSetStatus(auth.getUserId(), requestBody.getDomainId(), requestBody.getIds(),
                requestBody.getStatus(), requestBody.getDomainType());
        return Result.success();
    }

    @PostMapping("/records/batch/delete")
    public Result<Void> batchDelete(@RequestBody @Valid DnsApiBatchDeleteRequest requestBody, HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.batchDelete(auth.getUserId(), requestBody.getDomainId(), requestBody.getIds(), requestBody.getDomainType());
        return Result.success();
    }

    @PostMapping("/records/batch/ttl")
    public Result<Void> batchUpdateTtl(@RequestBody @Valid BatchDnsTtlRequest requestBody, HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.batchUpdateTtl(auth.getUserId(), requestBody.getDomainId(), requestBody.getIds(),
                requestBody.getTtl(), requestBody.getDomainType());
        return Result.success();
    }

    @PostMapping("/records/batch/line")
    public Result<Void> batchUpdateLine(@RequestBody @Valid BatchDnsLineRequest requestBody, HttpServletRequest request) {
        DnsApiAuthResult auth = dnsApiKeyService.authenticate(request);
        dnsApiService.batchUpdateLine(auth.getUserId(), requestBody.getDomainId(), requestBody.getIds(),
                requestBody.getLine(), requestBody.getDomainType());
        return Result.success();
    }

    private void validateRecordRequest(DnsRecordRequest request) {
        Set<ConstraintViolation<DnsRecordRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new BusinessException(400, violations.iterator().next().getMessage());
        }
    }
}
