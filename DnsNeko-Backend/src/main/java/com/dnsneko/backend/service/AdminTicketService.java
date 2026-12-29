package com.dnsneko.backend.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台工单管理服务
 */
@Service
@RequiredArgsConstructor
public class AdminTicketService {

    private final TicketMapper ticketMapper;
    private final TicketReplyMapper ticketReplyMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    /**
     * 获取工单列表
     */
    public IPage<TicketVO> getTicketList(Integer page, Integer size, String keyword, Integer status, Integer priority) {
        Page<Ticket> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Ticket> query = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            List<Long> matchedUserIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .select(User::getId)
                            .and(wrapper -> wrapper.like(User::getUsername, keyword).or().like(User::getEmail, keyword)))
                    .stream()
                    .map(User::getId)
                    .toList();
            query.and(wrapper -> {
                wrapper.like(Ticket::getTitle, keyword);
                if (!matchedUserIds.isEmpty()) {
                    wrapper.or().in(Ticket::getUserId, matchedUserIds);
                }
            });
        }

        if (status != null) {
            query.eq(Ticket::getStatus, status);
        }

        if (priority != null) {
            query.eq(Ticket::getPriority, priority);
        }

        query.orderByDesc(Ticket::getPriority)
             .orderByDesc(Ticket::getId);

        IPage<Ticket> result = ticketMapper.selectPage(pageParam, query);

        return result.convert(item -> {
            TicketVO vo = new TicketVO();
            BeanUtil.copyProperties(item, vo);
            vo.setCreateTime(item.getCreatedAt());

            // 获取提交人用户名
            User user = userMapper.selectById(item.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setAvatar(user.getAvatar());
            }

            return vo;
        });
    }

    /**
     * 获取工单详情
     */
    public TicketDetailVO getTicketDetail(Long id) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }
        
        TicketDetailVO vo = new TicketDetailVO();
        BeanUtil.copyProperties(ticket, vo);
        vo.setCreateTime(ticket.getCreatedAt());
        
        // 获取提交人信息
        User user = userMapper.selectById(ticket.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
        }
        
        // 获取回复列表
        LambdaQueryWrapper<TicketReply> replyQuery = new LambdaQueryWrapper<>();
        replyQuery.eq(TicketReply::getTicketId, id)
                  .orderByAsc(TicketReply::getId);
        
        List<TicketReply> replies = ticketReplyMapper.selectList(replyQuery);
        List<TicketReplyVO> replyVOs = replies.stream().map(item -> {
            TicketReplyVO replyVO = new TicketReplyVO();
            BeanUtil.copyProperties(item, replyVO);
            replyVO.setCreateTime(item.getCreatedAt());
            replyVO.setUserType(item.getAdminId() != null ? 1 : 0);
            
            // 设置回复人名称
            if (item.getAdminId() != null) {
                replyVO.setUsername("管理员"); // 实际应查询Admin表
            } else {
                replyVO.setUsername(user != null ? user.getUsername() : "用户");
                replyVO.setAvatar(user != null ? user.getAvatar() : null);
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
    public void replyTicket(Long adminId, Long id, TicketReplyRequest request) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }

        User user = userMapper.selectById(ticket.getUserId());

        // 创建回复记录
        TicketReply reply = new TicketReply();
        reply.setTicketId(id);
        reply.setAdminId(adminId);
        reply.setContent(request.getContent());
        reply.setIsInternal(0); // 暂不处理内部备注逻辑，默认公开
        
        ticketReplyMapper.insert(reply);
        
        // 更新工单状态为待用户回复
        ticket.setStatus(2); 
        ticket.setLastReplyTime(LocalDateTime.now());
        ticketMapper.updateById(ticket);

        if (user != null) {
            notificationService.notifyUserByTemplate(
                    user.getId(),
                    "ticket_admin_reply",
                    Map.of("ticketTitle", ticket.getTitle(), "replyContent", request.getContent()),
                    "ticket_reply"
            );
        }
    }

    /**
     * 关闭工单
     */
    @Transactional(rollbackFor = Exception.class)
    public void closeTicket(Long id) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(404, "工单不存在");
        }
        
        ticket.setStatus(3); // 已关闭
        ticket.setClosedTime(LocalDateTime.now());
        ticketMapper.updateById(ticket);

        notificationService.notifyUserByTemplate(
                ticket.getUserId(),
                "ticket_closed_admin",
                Map.of("ticketTitle", ticket.getTitle()),
                "ticket_closed"
        );
    }
}
