package com.dnsneko.backend.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.AdminRootDomainTransferExecuteRequest;
import com.dnsneko.backend.dto.AdminRootDomainTransferFinalizeRequest;
import com.dnsneko.backend.dto.AdminRootDomainTransferPreviewRequest;
import com.dnsneko.backend.entity.RootDomain;
import com.dnsneko.backend.entity.Subdomain;
import com.dnsneko.backend.mapper.SubdomainMapper;
import com.dnsneko.backend.service.RootDomainService;
import com.dnsneko.backend.service.RootDomainTransferService;
import com.dnsneko.backend.vo.AdminRootDomainTransferInfoVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/root-domain")
public class RootDomainController {

    @Autowired
    private RootDomainService rootDomainService;
    
    @Autowired
    private SubdomainMapper subdomainMapper;

    @Autowired
    private RootDomainTransferService rootDomainTransferService;

    @GetMapping("/list")
    public Result<IPage<RootDomain>> list(@RequestParam(defaultValue = "1") Long page,
                                          @RequestParam(defaultValue = "10") Long size,
                                          @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<RootDomain> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(RootDomain::getDomain, keyword);
        }
        wrapper.orderByDesc(RootDomain::getId);
        IPage<RootDomain> result = rootDomainService.page(new Page<>(page, size), wrapper);
        
        // Populate subdomain count
        if (result.getRecords() != null) {
            for (RootDomain root : result.getRecords()) {
                Long count = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                        .eq(Subdomain::getRootDomainId, root.getId()));
                root.setSubdomainCount(count);
            }
        }
        
        return Result.success(result);
    }

    @PostMapping("/save")
    public Result<Void> save(@RequestBody RootDomain rootDomain) {
        if (rootDomain.getId() == null) {
            // Check for duplicates
            long count = rootDomainService.count(new LambdaQueryWrapper<RootDomain>()
                    .eq(RootDomain::getDomain, rootDomain.getDomain()));
            if (count > 0) {
                return Result.error("Domain already exists");
            }
            rootDomainService.saveRootDomain(rootDomain);
        } else {
            // Update logic with status handling
            rootDomainService.updateRootDomain(rootDomain);
        }
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        // Check if subdomains exist
        Long count = subdomainMapper.selectCount(new LambdaQueryWrapper<Subdomain>()
                .eq(Subdomain::getRootDomainId, id));
        if (count > 0) {
            return Result.error("该根域名下存在子域名，无法删除。请先删除所有子域名。");
        }
        rootDomainService.removeById(id);
        return Result.success();
    }

    @PostMapping("/transfer/preview")
    public Result<AdminRootDomainTransferInfoVO> previewTransfer(@RequestBody AdminRootDomainTransferPreviewRequest request) {
        return Result.success(rootDomainTransferService.preview(request));
    }

    @PostMapping("/transfer/execute")
    public Result<AdminRootDomainTransferInfoVO> executeTransfer(@RequestBody AdminRootDomainTransferExecuteRequest request) {
        return Result.success(rootDomainTransferService.execute(request));
    }

    @PostMapping("/transfer/finalize")
    public Result<AdminRootDomainTransferInfoVO> finalizeTransfer(@RequestBody AdminRootDomainTransferFinalizeRequest request) {
        return Result.success(rootDomainTransferService.finalizeTransfer(request));
    }
}
