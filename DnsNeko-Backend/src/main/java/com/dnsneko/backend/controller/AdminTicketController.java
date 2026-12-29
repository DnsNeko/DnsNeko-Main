package com.dnsneko.backend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dnsneko.backend.common.Result;
import com.dnsneko.backend.dto.TicketReplyRequest;
import com.dnsneko.backend.service.AdminTicketService;
import com.dnsneko.backend.vo.TicketDetailVO;
import com.dnsneko.backend.vo.TicketVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 后台工单管理控制器
 */
@RestController
@RequestMapping("/api/admin/ticket")
@RequiredArgsConstructor
public class AdminTicketController {

    private final AdminTicketService adminTicketService;

    /**
     * 获取工单列表
     */
    @GetMapping("/list")
    public Result<IPage<TicketVO>> getTicketList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer priority) {
        return Result.success(adminTicketService.getTicketList(page, size, keyword, status, priority));
    }

    /**
     * 获取工单详情
     */
    @GetMapping("/detail/{id}")
    public Result<TicketDetailVO> getTicketDetail(@PathVariable Long id) {
        return Result.success(adminTicketService.getTicketDetail(id));
    }

    /**
     * 回复工单
     */
    @PostMapping("/reply/{id}")
    public Result<Void> replyTicket(
            @PathVariable Long id,
            @RequestBody @Valid TicketReplyRequest request,
            HttpServletRequest httpRequest) {
        Long adminId = (Long) httpRequest.getAttribute("userId");
        adminTicketService.replyTicket(adminId, id, request);
        return Result.success();
    }

    /**
     * 关闭工单
     */
    @PostMapping("/close/{id}")
    public Result<Void> closeTicket(@PathVariable Long id) {
        adminTicketService.closeTicket(id);
        return Result.success();
    }
}
