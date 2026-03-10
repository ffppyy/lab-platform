package com.lab.config;

import com.lab.common.Result;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 *
 * @author lab
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * JWT过期异常 → HTTP 401
     */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler(ExpiredJwtException.class)
    public Result<Void> handleExpiredJwtException(ExpiredJwtException e) {
        log.warn("JWT已过期: {}", e.getMessage());
        return Result.unauthorized("登录已过期，请重新登录");
    }

    /**
     * 其他JWT异常 → HTTP 401
     */
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler(JwtException.class)
    public Result<Void> handleJwtException(JwtException e) {
        log.warn("JWT验证失败: {}", e.getMessage());
        return Result.unauthorized("无效的登录凭证，请重新登录");
    }
}
