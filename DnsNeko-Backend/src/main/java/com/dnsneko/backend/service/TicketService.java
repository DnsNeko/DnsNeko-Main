package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.dto.TicketCreateRequest;
import com.dnsneko.backend.dto.TicketReplyRequest;
import com.dnsneko.backend.entity.Ticket;
import com.dnsneko.backend.entity.TicketReply;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.TicketMapper;
import com.dnsneko.backend.mapper.TicketReplyMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.TicketDetailVO;
import com.dnsneko.backend.vo.TicketReplyVO;
import com.dnsneko.backend.vo.TicketVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工单服务类
 */
@Service
@RequiredArgsConstructor
public class TicketService {

    private static final DateTimeFormatter TICKET_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TicketMapper ticketMapper;
    private final TicketReplyMapper ticketReplyMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final UserRestrictionService userRestrictionService;
    private final AdminMailNotificationService adminMailNotificationService;

    /**
     * 获取工单列表
     */
    public IPage<TicketVO> getTicketList(Long userId, Integer page, Integer size, Integer status) {
        Page<Ticket> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Ticket> query = new LambdaQueryWrapper<>();
        query.eq(Ticket::getUserId, userId);
        
        if (status != null) {
            query.eq(Ticket::getStatus, status);
        }
        
        query.orderByDesc(Ticket::getId);
        
        IPage<Ticket> result = ticketMapper.selectPage(pageParam, query);
        
        return result.convert(item -> {
            TicketVO vo = new TicketVO();
            BeanUtil.copyProperties(item, vo);
            vo.setCreateTime(item.getCreatedAt());
            return vo;
        });
    }

    /**
     * 创建工单
     */
    @Transactional(rollbackFor = Exception.class)
    public void createTicket(Long userId, TicketCreateRequest request) {
        userRestrictionService.assertCanSubmitTicket(userId);
        User user = userMapper.selectById(userId);
        LocalDateTime createdAt = LocalDateTime.now();
        Ticket ticket = new Ticket();
        ticket.setUserId(userId);
        ticket.setTitle(request.getTitle());
        ticket.setCategory(request.getCategory());
        ticket.setContent(request.getContent());
        ticket.setPriority(request.getPriority());
        ticket.setStatus(0); // 待处理
        ticket.setCreatedAt(createdAt);
        
        ticketMapper.insert(ticket);

        if (user != null) {
            adminMailNotificationService.notifyByTemplate(
                    "admin_ticket_create_notice_mail",
                    Map.of(
                            "username", user.getUsername(),
                            "email", user.getEmail(),
                            "ticketTitle", ticket.getTitle(),
                            "category", ticket.getCategory(),
                            "priority", String.valueOf(ticket.getPriority()),
                            "createdAt", createdAt.format(TICKET_TIME_FORMATTER),
                            "ticketContent", ticket.getContent()
                    ),
                    "admin_ticket_create_notice"
            );
        }

        notificationService.notifyUserByTemplate(
                userId,
                "ticket_create",
                Map.of("ticketTitle", ticket.getTitle()),
                "ticket_create"
        );
    }

    /**
     * 获取工单详情
     */
    public TicketDetailVO getTicketDetail(Long userId, Long id) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }
        
        if (!ticket.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该工单");
        }
        
        TicketDetailVO vo = new TicketDetailVO();
        BeanUtil.copyProperties(ticket, vo);
        vo.setCreateTime(ticket.getCreatedAt());
        
        // 获取提交人信息
        User user = userMapper.selectById(ticket.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
        }
        
        // 获取回复列表
        LambdaQueryWrapper<TicketReply> replyQuery = new LambdaQueryWrapper<>();
        replyQuery.eq(TicketReply::getTicketId, id)
                  .eq(TicketReply::getIsInternal, 0) // 不显示内部备注
                  .orderByAsc(TicketReply::getId);
        
        List<TicketReply> replies = ticketReplyMapper.selectList(replyQuery);
        List<TicketReplyVO> replyVOs = replies.stream().map(item -> {
            TicketReplyVO replyVO = new TicketReplyVO();
            BeanUtil.copyProperties(item, replyVO);
            replyVO.setCreateTime(item.getCreatedAt());
            replyVO.setUserType(item.getAdminId() != null ? 1 : 0);
            
            // 设置回复人名称
            if (item.getAdminId() != null) {
                replyVO.setUsername("管理员"); // 或查询管理员表
            } else {
                replyVO.setUsername(user != null ? user.getUsername() : "用户");
            }
            
            return replyVO;
        }).collect(Collectors.toList());
        
        vo.setReplies(replyVOs);
        
        return vo;
    }

    /**
     * 回复工单
     */
    @Transactional(rollbackFor = Exception.class)
    public void replyTicket(Long userId, Long id, TicketReplyRequest request) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }
        
        if (!ticket.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权回复该工单");
        }
        
        if (ticket.getStatus() == 3) {
            throw new BusinessException(400, "工单已关闭，无法回复");
        }

        // 创建回复记录
        LocalDateTime replyTime = LocalDateTime.now();
        TicketReply reply = new TicketReply();
        reply.setTicketId(id);
        reply.setUserId(userId);
        reply.setContent(request.getContent());
        reply.setIsInternal(0);
        reply.setCreatedAt(replyTime);
        
        ticketReplyMapper.insert(reply);
        
        // 更新工单状态
        ticket.setStatus(0); // 变更为待处理
        ticket.setLastReplyTime(LocalDateTime.now());
        ticketMapper.updateById(ticket);

        User user = userMapper.selectById(userId);
        if (user != null) {
            adminMailNotificationService.notifyByTemplate(
                    "admin_ticket_user_reply_notice_mail",
                    Map.of(
                            "username", user.getUsername(),
                            "email", user.getEmail(),
                            "ticketTitle", ticket.getTitle(),
                            "replyTime", replyTime.format(TICKET_TIME_FORMATTER),
                            "replyContent", reply.getContent()
                    ),
                    "admin_ticket_user_reply_notice"
            );
        }
    }

    /**
     * 关闭工单
     */
    @Transactional(rollbackFor = Exception.class)
    public void closeTicket(Long userId, Long id) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }
        
        if (!ticket.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作该工单");
        }
        
        ticket.setStatus(3); // 已关闭
        ticket.setClosedTime(LocalDateTime.now());
        ticketMapper.updateById(ticket);

        notificationService.notifyUserByTemplate(
                userId,
                "ticket_closed_user",
                Map.of("ticketTitle", ticket.getTitle()),
                "ticket_closed"
        );
    }
}
