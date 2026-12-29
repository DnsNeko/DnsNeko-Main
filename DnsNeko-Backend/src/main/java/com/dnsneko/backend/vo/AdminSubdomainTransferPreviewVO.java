package com.dnsneko.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminSubdomainTransferPreviewVO {

    private Long subdomainId;
    private String fullDomain;
    private Integer status;
    private Integer recordCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime registerTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;

    private Long fromUserId;
    private String fromUid;
    private String fromUsername;

    private Long toUserId;
    private String toUid;
    private String toUsername;
}
