package com.dnsneko.backend.exception;

import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.util.I18nUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

/**
 * 全局异常处理器（响应文案按 Accept-Language 多语言解析）
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        String message = I18nUtil.resolveExceptionMessage(
                e.getMessageKey(),
                e.getErrorCode(),
                e.getMessage(),
                e.getArgs()
        );
        log.error("业务异常: {}", message);
        return Result.error(e.getCode(), e.getErrorCode(), message);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String raw = fieldError != null ? fieldError.getDefaultMessage() : null;
        String message = I18nUtil.getOrDefault(raw, I18nUtil.get("error.validation"));
        log.error("参数校验失败: {}", message);
        return Result.error(400, message);
    }

    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String raw = fieldError != null ? fieldError.getDefaultMessage() : null;
        String message = I18nUtil.getOrDefault(raw, I18nUtil.get("error.bind"));
        log.error("参数绑定失败: {}", message);
        return Result.error(400, message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        String name = e.getName();
        String messageKey = "domainId".equals(name) ? "error.domain_id_invalid" : "error.param_format";
        String message = I18nUtil.get(messageKey);
        log.error("参数类型转换失败: {}", message);
        return Result.error(400, message);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public Result<Void> handleNoHandlerFoundException(NoHandlerFoundException e) {
        log.warn("接口不存在: {} {}", e.getHttpMethod(), e.getRequestURL());
        return Result.error(404, I18nUtil.get("error.not_found"));
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        String exceptionName = e.getClass().getName();
        if ("org.apache.catalina.connector.ClientAbortException".equals(exceptionName)) {
            log.warn("客户端已断开连接: {}", e.getMessage());
            return null;
        }
        if (e instanceof org.springframework.http.converter.HttpMessageNotWritableException) {
            log.warn("响应格式转换或写入失败: {}", e.getMessage());
            return null;
        }
        log.error("系统异常: ", e);
        return Result.error(I18nUtil.get("error.system"));
    }
}
