package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.TicketReply;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工单回复Mapper接口
 */
@Mapper
public interface TicketReplyMapper extends BaseMapper<TicketReply> {
}
