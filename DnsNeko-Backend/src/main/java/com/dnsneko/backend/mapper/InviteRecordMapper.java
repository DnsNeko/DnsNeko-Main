package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.InviteRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 邀请记录 Mapper
 */
@Mapper
public interface InviteRecordMapper extends BaseMapper<InviteRecord> {
}
