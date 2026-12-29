package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class ContentScanHitVO {
    private Long id;
    private String keyword;
    private String snippetContent;
    private String extendedContent;
    private Integer hitCount;
}
