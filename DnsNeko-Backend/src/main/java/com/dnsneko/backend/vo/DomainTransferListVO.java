package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DomainTransferListVO {

    private Long id;

    private Integer status;

    private String statusText;

    private Integer domainCount;

    private List<String> domains;

    private String counterpartUsername;

    private String counterpartAvatar;

    private String counterpartMaskedEmail;

    private LocalDateTime createTime;

    private LocalDateTime expireAt;

    private LocalDateTime handledAt;
}
