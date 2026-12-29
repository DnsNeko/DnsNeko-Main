package com.dnsneko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 推广作品提交请求
 */
@Data
public class PromotionSubmitRequest {

    @NotBlank(message = "作品链接不能为空")
    @Size(max = 500, message = "作品链接长度不能超过500个字符")
    @Pattern(regexp = "^https?://.+", message = "请输入有效的 http 或 https 链接")
    private String workUrl;
}
