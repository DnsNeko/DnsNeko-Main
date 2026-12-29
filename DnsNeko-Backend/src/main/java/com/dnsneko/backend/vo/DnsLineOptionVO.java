package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class DnsLineOptionVO {

    private String label;

    private String value;

    private String category;

    private Boolean available;

    private String planCode;
}
