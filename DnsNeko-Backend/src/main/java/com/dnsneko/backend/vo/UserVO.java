package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息VO
 */
@Data
public class UserVO {
    
    private Long id;
    
    private String uid;
    
    private String username;
    
    private String email;
    
    private Integer status;
    
    private String role; // user, admin

    private String banReason;
    
    private Integer twoFactorEnabled;
    
    private LocalDateTime lastLoginTime;
    
    private String lastLoginIp;
    
    private String lastLoginLocation;
    
    private LocalDateTime registerTime;

    private LocalDateTime lastEmailChangeTime;

    private String avatar;

    private String registerIp;

    private Integer domainLimit;

    private Long domainCount;

    private Long dnsRecordCount;

    private Long ticketCount;

    private Long openTicketCount;

    private Long registeredDays;

    private LocalDateTime nextEmailChangeTime;

    // 扩展资料
    private String realName;
    private String phone;
    private String country;
    private String occupation;
    private String githubUsername;
    private String socialUrl;
    private Integer mailPushPreference;
    private String otherInfo;

    // Whois 域名联系人
    private Integer whoisPublic;
    private String whoisContactName;
    private String whoisContactCountry;
    private String whoisContactEmail;
    private String whoisContactLinks;

    private Integer restrictRegisterDomain;

    private Integer restrictTransferDomain;

    private Integer restrictSubmitTicket;

    private Integer restrictModifyDns;

    private Integer restrictAddDeleteDns;

    private Integer restrictModifyProfile;

    private String adminNote;

    /** GitHub OAuth 账号绑定（高级域名验证） */
    private GithubBindingDetailVO githubBinding;
}
