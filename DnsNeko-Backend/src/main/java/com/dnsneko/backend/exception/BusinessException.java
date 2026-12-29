package com.dnsneko.backend.exception;

import lombok.Getter;

/**
 * 业务异常类。
 * <p>
 * 推荐 {@link #of(Integer, String)} / {@link #of(Integer, String, Object...)}，
 * 由全局异常处理器按 Accept-Language 解析多语言文案。
 * 仍可传入中文 message 作为尚未迁移文案的回退。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;
    private final String errorCode;
    /** MessageSource 键；为空时优先用 errorCode，再用 getMessage() 原文 */
    private final String messageKey;
    private final Object[] args;

    public BusinessException(String message) {
        super(message);
        this.code = 500;
        this.errorCode = null;
        this.messageKey = null;
        this.args = null;
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
        this.errorCode = null;
        this.messageKey = null;
        this.args = null;
    }

    /**
     * 兼容旧调用：errorCode + 中文回退文案。处理器会优先按 errorCode 查多语言，找不到再用 message。
     */
    public BusinessException(Integer code, String errorCode, String message) {
        super(message);
        this.code = code;
        this.errorCode = errorCode;
        this.messageKey = errorCode;
        this.args = null;
    }

    private BusinessException(Integer code, String errorCode, String messageKey, String fallbackMessage, Object[] args) {
        super(fallbackMessage != null ? fallbackMessage : (messageKey != null ? messageKey : errorCode));
        this.code = code;
        this.errorCode = errorCode;
        this.messageKey = messageKey;
        this.args = args;
    }

    /** 按 errorCode 解析多语言文案 */
    public static BusinessException of(Integer code, String errorCode) {
        return new BusinessException(code, errorCode, errorCode, errorCode, null);
    }

    /** 按 errorCode 解析多语言文案（带占位参数） */
    public static BusinessException of(Integer code, String errorCode, Object... args) {
        return new BusinessException(code, errorCode, errorCode, errorCode, args);
    }

    /**
     * errorCode 供前端分支；messageKey 用于多语言（可与 errorCode 不同，例如带原因的变体）。
     */
    public static BusinessException ofKey(Integer code, String errorCode, String messageKey, Object... args) {
        return new BusinessException(code, errorCode, messageKey, messageKey, args);
    }

    /** 仅文案键、无稳定 errorCode */
    public static BusinessException keyed(Integer code, String messageKey, Object... args) {
        return new BusinessException(code, null, messageKey, messageKey, args);
    }
}
