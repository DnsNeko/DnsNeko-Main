package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 推广作品审核请求
 */
@Data
public class PromotionReviewRequest {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    @Min(value = 1, message = "Stars数量至少为1")
    @Max(value = 100000, message = "Stars数量不能超过100000")
    private Integer starsAmount;

    @Size(max = 500, message = "拒绝原因长度不能超过500个字符")
    private String rejectReason;
}
