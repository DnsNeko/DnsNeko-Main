package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.service.MessageService;
import com.dnsneko.backend.vo.MessageVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 消息控制器
 */
@RestController
@RequestMapping("/api/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    /**
     * 获取消息列表
     */
    @GetMapping("/list")
    public Result<IPage<MessageVO>> getMessageList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Boolean read,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(messageService.getUserMessages(userId, page, size, read));
    }

    /**
     * 标记消息为已读
     */
    @PostMapping("/read/{id}")
    public Result<Void> markRead(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        messageService.markRead(userId, id);
        return Result.success();
    }

    /**
     * 标记所有消息为已读
     */
    @PostMapping("/read/all")
    public Result<Void> markAllRead(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        messageService.markAllRead(userId);
        return Result.success();
    }
}
