package com.dnsneko.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户 GitHub 账号绑定
 */
@Data
@TableName("user_github_binding")
public class UserGithubBinding {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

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

    private String githubNodeId;

    private String githubType;

    private Integer githubPublicRepos;

    private Integer githubFollowers;

    private Integer githubFollowing;

    private LocalDateTime githubCreatedAt;

    private String rawProfileJson;

    private LocalDateTime boundAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
