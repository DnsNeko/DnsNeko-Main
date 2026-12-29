package com.dnsneko.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新DNS记录备注请求
 */
@Data
public class UpdateDnsRemarkRequest {

    @Size(max = 30, message = "备注长度不能超过30个字符")
    private String remark;
}
