package com.dnsneko.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台用户详情中的 GitHub 绑定信息
 */
@Data
public class GithubBindingDetailVO {

    private Boolean bound;

    private Boolean valid;

    private Long githubId;

    private String githubLogin;

    private String githubName;

    private String githubEmail;

    private String githubAvatarUrl;

    private String githubProfileUrl;

    private String githubBio;

    private String githubCompany;

    private String githubLocation;

    private String githubBlog;

    private String githubType;

    private Integer githubPublicRepos;

    private Integer githubFollowers;

    private Integer githubFollowing;

    private LocalDateTime githubCreatedAt;

    private LocalDateTime boundAt;
}
