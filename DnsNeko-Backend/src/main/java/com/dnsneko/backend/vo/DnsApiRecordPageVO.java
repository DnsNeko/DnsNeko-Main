package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class DnsApiRecordPageVO {

    private Long domainId;

    private String domain;

    /** internal / external */
    private String domainType;

    private List<DnsRecordVO> records;

    private Long total;

    private Long size;

    private Long current;

    private Long pages;
}
