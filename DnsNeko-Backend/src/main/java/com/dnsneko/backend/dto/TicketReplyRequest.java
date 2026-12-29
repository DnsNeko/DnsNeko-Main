package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 回复工单请求
 */
@Data
public class TicketReplyRequest {

    @NotBlank(message = "回复内容不能为空")
    private String content;
}
