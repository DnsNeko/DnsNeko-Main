package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.MessageSendRequest;
import com.dnsneko.backend.service.AdminMessageService;
import com.dnsneko.backend.vo.AdminMessageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台消息管理控制器
 */
@RestController
@RequestMapping("/api/admin/message")
@RequiredArgsConstructor
public class AdminMessageController {

    private final AdminMessageService adminMessageService;

    /**
     * 获取消息列表
     */
    @GetMapping("/list")
    public Result<IPage<AdminMessageVO>> getMessageList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        return Result.success(adminMessageService.getMessageList(page, size, type, keyword));
    }

    /**
     * 发送消息
     */
    @PostMapping("/send")
    public Result<Void> sendMessage(@RequestBody @Valid MessageSendRequest request) {
        adminMessageService.sendMessage(request);
        return Result.success();
    }

    /**
     * 删除消息
     */
    @DeleteMapping("/delete/{id}")
    public Result<Void> deleteMessage(@PathVariable Long id) {
        adminMessageService.deleteMessage(id);
        return Result.success();
    }
}
