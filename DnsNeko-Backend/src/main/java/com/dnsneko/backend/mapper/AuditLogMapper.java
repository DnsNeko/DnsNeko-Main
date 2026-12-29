package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作审计日志Mapper接口
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
