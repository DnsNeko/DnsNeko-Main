package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SelfServiceVerificationCreateRequest {

    @NotBlank(message = "用途不能为空")
    private String purpose;

    @NotBlank(message = "平台不能为空")
    private String platform;

    /**
     * 部分平台（如 Vercel）只需要单个 Token，因此此字段在该场景下可为空。
     */
    private String accessKey;

    @NotBlank(message = "凭证不能为空")
    private String secretKey;

    /**
     * 已有子域名 ID。腾讯云 / 阿里云 等流程必填。
     */
    private Long domainId;

    /**
     * 自定义域名输入。Vercel 等支持深层子域的流程必填，必须属于当前账号下状态正常的子域名（含其下子层级）。
     */
    private String customDomain;

    /**
     * Vercel 等平台流程必填的项目 ID。
     */
    private String projectId;
}
