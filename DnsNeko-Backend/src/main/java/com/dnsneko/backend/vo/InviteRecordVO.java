package com.dnsneko.backend.vo;

import lombok.Data;

/**
 * 邀请记录 VO
 */
@Data
public class InviteRecordVO {

    private Long id;

    /** 被邀请人用户名（已脱敏） */
    private String inviteeUsername;

    private String invitedAt;

    /** 邀请人获得的 Stars 数量 */
    private Integer starsEarned;
}
