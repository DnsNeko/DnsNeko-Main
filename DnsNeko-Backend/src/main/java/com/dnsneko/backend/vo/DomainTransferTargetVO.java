package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class DomainTransferTargetVO {

    private Long userId;

    private String username;

    private String email;

    private String maskedEmail;

    private String avatar;
}
