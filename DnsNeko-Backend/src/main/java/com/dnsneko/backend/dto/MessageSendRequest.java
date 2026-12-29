package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 发送消息请求
 */
@Data
public class MessageSendRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "内容不能为空")
    private String content;

    @NotBlank(message = "消息类型不能为空")
    private String type; // 公告, 系统通知, etc.

    @NotNull(message = "目标类型不能为空")
    private Integer targetType; // 0-全部用户, 1-指定用户

    private List<Long> targetUserIds; // 指定用户ID列表

    private Integer sendEmail; // 0-否, 1-是
}
