package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class GithubBindingStatusVO {

    private Boolean bound;

    private Boolean valid;

    private Boolean verifyEnabled;

    private Integer minAccountYears;

    /** 满足注册年限要求的最早 GitHub 注册日期 */
    private LocalDateTime requiredCreatedBefore;

    private String githubLogin;

    private String githubName;

    private String githubAvatarUrl;

    private String githubProfileUrl;

    private LocalDateTime githubCreatedAt;

    private LocalDateTime boundAt;

    private String message;
}
