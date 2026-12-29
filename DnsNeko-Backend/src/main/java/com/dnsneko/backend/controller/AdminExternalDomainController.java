package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DomainStatusRequest;
import com.dnsneko.backend.service.AdminExternalDomainService;
import com.dnsneko.backend.vo.AdminExternalDomainDetailVO;
import com.dnsneko.backend.vo.AdminExternalDomainVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/external-domain")
@RequiredArgsConstructor
public class AdminExternalDomainController {

    private final AdminExternalDomainService adminExternalDomainService;

    @GetMapping("/list")
    public Result<IPage<AdminExternalDomainVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(adminExternalDomainService.list(page, size, keyword, status));
    }

    @GetMapping("/detail/{id}")
    public Result<AdminExternalDomainDetailVO> detail(@PathVariable Long id) {
        return Result.success(adminExternalDomainService.getDetail(id));
    }

    @PostMapping("/status/{id}")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody @Valid DomainStatusRequest request) {
        adminExternalDomainService.updateStatus(id, request);
        return Result.success();
    }

    @PostMapping("/refresh-ns/{id}")
    public Result<Void> refreshNs(@PathVariable Long id) {
        adminExternalDomainService.refreshNs(id);
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminExternalDomainService.delete(id);
        return Result.success();
    }
}
