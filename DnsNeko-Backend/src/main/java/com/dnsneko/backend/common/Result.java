package com.dnsneko.backend.common;

import com.dnsneko.backend.util.I18nUtil;
import lombok.Data;

/**
 * 统一响应结果类
 */
@Data
public class Result<T> {
    
    private Integer code;
    
    private String errorCode;
    
    private String message;
    
    private T data;
    
    public static <T> Result<T> success() {
        return success(null);
    }
    
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(I18nUtil.getOrDefault("common.success", "success"));
        result.setData(data);
        return result;
    }
    
    public static <T> Result<T> error(String message) {
        return error(500, message);
    }
    
    public static <T> Result<T> error(Integer code, String message) {
        return error(code, null, message);
    }

    public static <T> Result<T> error(Integer code, String errorCode, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setErrorCode(errorCode);
        result.setMessage(message);
        return result;
    }
}
