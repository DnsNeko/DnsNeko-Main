package com.dnsneko.backend.controller;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.PowerDnsGeoLineCatalog;
import com.dnsneko.backend.vo.GeoLineCatalogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dns")
@RequiredArgsConstructor
public class PowerDnsGeoLineController {

    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;

    @GetMapping("/geo-lines")
    public Result<GeoLineCatalogVO> getGeoLines() {
        return Result.success(powerDnsGeoLineCatalog.getCatalog());
    }
}
