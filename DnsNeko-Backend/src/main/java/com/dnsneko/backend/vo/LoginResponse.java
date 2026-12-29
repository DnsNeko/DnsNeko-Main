package com.dnsneko.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应VO
 */
@Data
@AllArgsConstructor
public class LoginResponse {
    
    private String token;
    
    private UserVO user;
}
