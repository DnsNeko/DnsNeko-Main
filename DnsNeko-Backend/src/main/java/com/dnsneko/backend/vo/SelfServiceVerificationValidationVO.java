package com.dnsneko.backend.vo;

import lombok.Data;

import java.util.List;

@Data
public class SelfServiceVerificationValidationVO {

    private String domain;

    private String platform;

    private String platformName;

    private String manageUrl;

    /**
     * 仅腾讯云 / 阿里云等平台返回的 TXT 记录信息。
     */
    private SelfServiceVerificationTxtRecordVO txtRecord;

    /**
     * 仅 Vercel 等需要在校验阶段选择项目的平台返回的项目列表。
     */
    private List<SelfServiceVerificationProjectVO> projects;

    /**
     * 是否需要在客户端再选择项目后才能进入下一步。
     */
    private Boolean requiresProjectSelection;
}
