package com.dnsneko.backend.vo;

import lombok.Data;

@Data
public class SelfServiceVerificationFlowVO {

    private String flowId;

    private Long userId;

    private Long domainId;

    private String domain;

    private String platform;

    private String platformName;

    private String manageUrl;

    private String status;

    private Integer step;

    private Integer progress;

    private String message;

    private String errorMessage;

    private Boolean cancellable;

    private String createdAt;

    private String updatedAt;

    /**
     * Vercel 等平台流程的项目 ID（如适用）。
     */
    private String projectId;

    /**
     * Vercel 等平台流程是否触发了 TXT 验证。null 表示尚未确定。
     */
    private Boolean txtVerificationTriggered;

    /**
     * 当前域名所属根域名是否允许使用自助验证。
     */
    private Boolean selfServiceVerificationAllowed;
}
