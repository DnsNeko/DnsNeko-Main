package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class ExternalDomainDnssecVO {

    private boolean enabled;
    private List<String> dsRecords;
}
