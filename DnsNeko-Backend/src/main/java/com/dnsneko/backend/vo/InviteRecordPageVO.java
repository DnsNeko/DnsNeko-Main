package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

/**
 * 邀请记录分页 VO
 */
@Data
public class InviteRecordPageVO {

    /** 邀请总人数 */
    private Long totalInvited;

    /** 累计获得 Stars 总数 */
    private Integer totalStarsEarned;

    private List<InviteRecordVO> records;

    private Long total;

    private Long current;

    private Long size;

    private Long pages;
}
