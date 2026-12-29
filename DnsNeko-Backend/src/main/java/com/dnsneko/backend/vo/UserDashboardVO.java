package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户仪表盘数据VO
 */
@Data
public class UserDashboardVO {
    private Long domainCount;
    private Long dnsRecordCount; // 暂时可能无法获取，先预留
    private Long unreadMessageCount;
    private Long pendingTicketCount;
    private Long pendingTransferInCount;
    private Long pendingReplyTicketCount;
    
    private List<DashboardMessageVO> recentMessages;
    private List<DashboardDomainVO> recentDomains;
    private List<DashboardMessageVO> announcements;
    
    @Data
    public static class DashboardMessageVO {
        private Long id;
        private String title;
        private String type;
        private LocalDateTime time;
        private Boolean read;
    }
    
    @Data
    public static class DashboardDomainVO {
        private Long id;
        private String domain;
        private LocalDateTime time;
        private LocalDateTime expireTime;
        /** 注册层级：0-免费, 1-高级 */
        private Integer registerTier;
    }
}
