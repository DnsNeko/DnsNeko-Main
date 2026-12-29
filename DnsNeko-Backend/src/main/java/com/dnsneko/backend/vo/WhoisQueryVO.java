package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Whois 查询结果 VO
 */
@Data
public class WhoisQueryVO {

    /**
     * 完整域名
     */
    private String domain;

    /**
     * 域名状态：Registered / Forbidden / Frozen / Banned
     */
    private String status;

    /**
     * 联系人/主体名称
     */
    private String contactName;

    /**
     * 联系人所在国家
     */
    private String contactCountry;

    /**
     * 联系人邮箱
     */
    private String contactEmail;

    /**
     * Links/其他
     */
    private String contactLinks;

    /**
     * NS 服务器列表
     */
    private List<String> nameServers;

    /**
     * 注册时间
     */
    private LocalDateTime registerTime;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;
}
