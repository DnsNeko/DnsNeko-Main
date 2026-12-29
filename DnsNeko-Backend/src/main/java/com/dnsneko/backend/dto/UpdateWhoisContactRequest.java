package com.dnsneko.backend.dto;

import lombok.Data;

/**
 * 更新 Whois 域名联系人请求
 */
@Data
public class UpdateWhoisContactRequest {

    private Integer whoisPublic;

    private String whoisContactName;

    private String whoisContactCountry;

    private String whoisContactEmail;

    private String whoisContactLinks;
}
