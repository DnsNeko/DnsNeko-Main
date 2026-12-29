package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class DnsApiDomainPageVO {

    private List<DnsApiDomainListVO> domains;

    private Long total;

    private Long size;

    private Long current;

    private Long pages;
}
