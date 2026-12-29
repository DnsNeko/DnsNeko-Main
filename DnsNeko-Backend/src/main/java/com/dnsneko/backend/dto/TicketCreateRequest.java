package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建工单请求
 */
@Data
public class TicketCreateRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "分类不能为空")
    private String category;

    @NotNull(message = "优先级不能为空")
    private Integer priority;

    @NotBlank(message = "内容不能为空")
    private String content;
}
