package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新域名备注请求
 */
@Data
public class UpdateRemarkRequest {

    @Size(max = 30, message = "备注长度不能超过30个字符")
    private String userRemark;
}
