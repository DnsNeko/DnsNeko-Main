package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.UserRestrictionRequest;
import com.dnsneko.backend.dto.UserStatusRequest;
import com.dnsneko.backend.entity.UserRestriction;
import com.dnsneko.backend.service.AdminUserService;
import com.dnsneko.backend.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台用户管理控制器
 */
@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    /**
     * 获取用户列表
     */
    @GetMapping("/list")
    public Result<IPage<UserVO>> getUserList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) List<String> restrictions) {
        return Result.success(adminUserService.getUserList(page, size, keyword, status, restrictions));
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/detail/{id}")
    public Result<UserVO> getUserDetail(@PathVariable Long id) {
        return Result.success(adminUserService.getUserDetail(id));
    }

    /**
     * 更新用户状态
     */
    @PostMapping("/status/{id}")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody @Valid UserStatusRequest request) {
        adminUserService.updateUserStatus(id, request);
        return Result.success();
    }

    /**
     * 获取用户限制
     */
    @GetMapping("/restriction/{id}")
    public Result<UserRestriction> getUserRestriction(@PathVariable Long id) {
        return Result.success(adminUserService.getUserRestriction(id));
    }

    /**
     * 更新用户限制
     */
    @PostMapping("/restriction/{id}")
    public Result<Void> updateUserRestriction(@PathVariable Long id, @RequestBody UserRestrictionRequest request) {
        adminUserService.updateUserRestriction(id, request);
        return Result.success();
    }
}
