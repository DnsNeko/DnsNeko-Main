package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.annotation.AccountRateLimit;
import com.dnsneko.backend.annotation.TurnstileCheck;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.TicketCreateRequest;
import com.dnsneko.backend.dto.TicketReplyRequest;
import com.dnsneko.backend.service.TicketService;
import com.dnsneko.backend.vo.TicketDetailVO;
import com.dnsneko.backend.vo.TicketVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 工单控制器
 */
@RestController
@RequestMapping("/api/ticket")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    /**
     * 获取工单列表
     */
    @GetMapping("/list")
    public Result<IPage<TicketVO>> getTicketList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(ticketService.getTicketList(userId, page, size, status));
    }

    /**
     * 创建工单
     */
    @PostMapping("/create")
    @AccountRateLimit(key = "ticket:create", limit = 5, windowSeconds = 600, errorCode = "RATE_TICKET_CREATE", message = "工单提交过于频繁，请稍后再试")
    @TurnstileCheck("ticket_create")
    public Result<Void> createTicket(@RequestBody @Valid TicketCreateRequest request, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        ticketService.createTicket(userId, request);
        return Result.success();
    }

    /**
     * 获取工单详情
     */
    @GetMapping("/detail/{id}")
    public Result<TicketDetailVO> getTicketDetail(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return Result.success(ticketService.getTicketDetail(userId, id));
    }

    /**
     * 回复工单
     */
    @PostMapping("/reply/{id}")
    @AccountRateLimit(key = "ticket:reply", limit = 20, windowSeconds = 600, errorCode = "RATE_TICKET_REPLY", message = "工单回复过于频繁，请稍后再试")
    @TurnstileCheck("ticket_reply")
    public Result<Void> replyTicket(
            @PathVariable Long id, 
            @RequestBody @Valid TicketReplyRequest request, 
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        ticketService.replyTicket(userId, id, request);
        return Result.success();
    }

    /**
     * 关闭工单
     */
    @PostMapping("/close/{id}")
    public Result<Void> closeTicket(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        ticketService.closeTicket(userId, id);
        return Result.success();
    }
}
