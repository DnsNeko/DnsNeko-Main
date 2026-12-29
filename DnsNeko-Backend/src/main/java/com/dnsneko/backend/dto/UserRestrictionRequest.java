package com.dnsneko.backend.dto;

import lombok.Data;

/**
 * 用户功能限制请求
 */
@Data
public class UserRestrictionRequest {

    private Integer restrictRegisterDomain;

    private Integer restrictTransferDomain;

    private Integer restrictSubmitTicket;

    private Integer restrictModifyDns;

    private Integer restrictAddDeleteDns;

    private Integer restrictModifyProfile;

    private String adminNote;
}
