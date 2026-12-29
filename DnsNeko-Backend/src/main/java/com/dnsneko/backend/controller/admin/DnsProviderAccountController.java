package com.dnsneko.backend.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.entity.DnsProviderAccount;
import com.dnsneko.backend.service.DnsProviderAccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/dns-account")
public class DnsProviderAccountController {

    @Autowired
    private DnsProviderAccountService dnsProviderAccountService;

    @GetMapping("/list")
    public Result<IPage<DnsProviderAccount>> list(@RequestParam(defaultValue = "1") Long page,
                                                  @RequestParam(defaultValue = "10") Long size) {
        return Result.success(dnsProviderAccountService.pageWithRootDomainCount(new Page<>(page, size)));
    }

    @PostMapping("/save")
    public Result<Void> save(@RequestBody DnsProviderAccount account) {
        dnsProviderAccountService.saveAccount(account);
        return Result.success();
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody DnsProviderAccount account) {
        dnsProviderAccountService.saveAccount(account);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dnsProviderAccountService.deleteAccount(id);
        return Result.success();
    }

    @PostMapping("/sync/{id}")
    public Result<Void> sync(@PathVariable Long id) {
        dnsProviderAccountService.syncAccountInfo(id);
        return Result.success();
    }

    @GetMapping("/{id}/domains")
    public Result<Object> listProviderDomains(@PathVariable Long id,
                                              @RequestParam(defaultValue = "1") Long page,
                                              @RequestParam(defaultValue = "20") Long size) {
        return Result.success(dnsProviderAccountService.listDomainsFromProvider(id, page, size));
    }
    
    @GetMapping("/all")
    public Result<List<DnsProviderAccount>> listAll() {
        return Result.success(dnsProviderAccountService.listWithRootDomainCount());
    }
}
