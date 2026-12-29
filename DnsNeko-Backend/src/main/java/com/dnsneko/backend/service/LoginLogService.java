package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.entity.LoginLog;
import com.dnsneko.backend.mapper.LoginLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 登录日志服务
 */
@Service
@RequiredArgsConstructor
public class LoginLogService {

    private final LoginLogMapper loginLogMapper;
    private final IpLocationService ipLocationService;

    /**
     * 记录登录日志
     * @param userId 用户ID
     * @param username 用户名
     * @param userType 用户类型 0:普通用户 1:管理员
     * @param result 结果 0:成功 1:失败
     * @param failReason 失败原因
     * @param ip IP地址
     * @param userAgent User-Agent
     */
    @Async // 异步记录，不影响登录性能
    public void recordLogin(Long userId, String username, Integer userType, Integer result, String failReason, String ip, String userAgent) {
        recordLogin(userId, username, userType, result, failReason, ip, userAgent, null);
    }

    @Async // 异步记录，不影响登录性能
    public void recordLogin(Long userId, String username, Integer userType, Integer result, String failReason, String ip, String userAgent, String location) {
        if (result == null || result != 0) {
            return;
        }
        LoginLog log = new LoginLog();
        log.setUserId(userId != null ? userId : 0L);
        log.setUsername(username);
        log.setUserType(userType);
        log.setLoginResult(result);
        log.setFailReason(failReason);
        log.setLoginIp(ip);
        log.setLoginLocation(location != null ? location : ipLocationService.resolveLocation(ip));
        log.setUserAgent(userAgent);
        log.setLoginTime(LocalDateTime.now());
        
        loginLogMapper.insert(log);
    }

    /**
     * 获取用户登录日志
     */
    public IPage<LoginLog> getUserLoginLogs(Long userId, Integer page, Integer size) {
        Page<LoginLog> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<LoginLog> query = new LambdaQueryWrapper<>();
        query.eq(LoginLog::getUserId, userId)
             .eq(LoginLog::getUserType, 0) // 普通用户
             .orderByDesc(LoginLog::getId);
             
        return loginLogMapper.selectPage(pageParam, query);
    }
}
