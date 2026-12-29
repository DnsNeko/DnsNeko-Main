package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ArticleSaveRequest {

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 200, message = "文章标题不能超过200个字符")
    private String title;

    @Size(max = 500, message = "文章摘要不能超过500个字符")
    private String summary;

    @NotBlank(message = "文章内容不能为空")
    private String content;

    @NotBlank(message = "文章分类不能为空")
    private String category;

    @NotNull(message = "文章可见性不能为空")
    private Integer visibility;

    @NotNull(message = "文章置顶状态不能为空")
    private Integer pinned;
}
