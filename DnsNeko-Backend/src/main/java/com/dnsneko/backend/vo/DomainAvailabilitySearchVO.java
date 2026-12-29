package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class DomainAvailabilitySearchVO {

    private String prefix;

    private List<DomainAvailabilityResultVO> results;
}
