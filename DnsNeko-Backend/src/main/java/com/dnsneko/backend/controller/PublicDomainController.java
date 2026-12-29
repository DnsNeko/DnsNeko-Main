package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.DomainAvailabilitySearchRequest;
import com.dnsneko.backend.service.DomainAvailabilityService;
import com.dnsneko.backend.service.IpRateLimitService;
import com.dnsneko.backend.util.IpUtil;
import com.dnsneko.backend.vo.DomainAvailabilitySearchVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/domain")
@RequiredArgsConstructor
public class PublicDomainController {

    private final DomainAvailabilityService domainAvailabilityService;
    private final IpRateLimitService ipRateLimitService;

    @PostMapping("/search")
    public Result<DomainAvailabilitySearchVO> search(@RequestBody @Valid DomainAvailabilitySearchRequest request,
                                                     HttpServletRequest httpServletRequest) {
        ipRateLimitService.ensureAllowed(
                "domain-search",
                IpUtil.getClientIp(httpServletRequest),
                10,
                60,
                "域名查询过于频繁，请稍后再试"
        );
        return Result.success(domainAvailabilityService.search(request.getPrefix(), request.getLanguage()));
    }
}
