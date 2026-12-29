package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DomainTransferVO {

    private Long id;

    private Integer status;

    private Integer domainCount;

    private String statusText;

    private String targetKeyword;

    private String handleReason;

    private Long fromUserId;

    private String fromUsername;

    private String fromAvatar;

    private Long toUserId;

    private String toUsername;

    private String toAvatar;

    private String toMaskedEmail;

    private LocalDateTime createTime;

    private LocalDateTime expireAt;

    private LocalDateTime handledAt;

    private LocalDateTime cancelledAt;

    private Integer remainingDays;

    private Boolean canCancel;

    private Boolean canAccept;

    private Boolean canReject;

    private List<String> domains;

    private List<DomainTransferDomainVO> domainDetails;
}
