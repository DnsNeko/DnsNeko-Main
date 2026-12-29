package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

/**
 * 商店概览 VO
 */
@Data
public class ShopOverviewVO {

    private Integer stars;

    private Integer starsSpent;

    private Integer domainLimit;

    private Long domainCount;

    private Boolean selfVerificationUnlocked;

    private Boolean shopEnabled;

    private Boolean promotionEnabled;

    private Integer promotionStarsMin;

    private Integer promotionStarsMax;

    private Boolean inviteEnabled;

    private String inviteCode;

    private Long inviteCount;

    private Integer inviteStarsInviter;

    private Integer inviteStarsInvitee;

    private Integer inviteStarsEarned;

    private List<ShopProductVO> products;
}
