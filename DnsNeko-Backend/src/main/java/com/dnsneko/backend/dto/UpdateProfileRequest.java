package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Email;
import lombok.Data;

/**
 * 更新个人资料请求
 */
@Data
public class UpdateProfileRequest {

    private String realName;

    private String phone;

    private String country;

    private String occupation;

    private String githubUsername;

    private String socialUrl;

    private Integer mailPushPreference;

    private String otherInfo;

    private String avatar;
}
