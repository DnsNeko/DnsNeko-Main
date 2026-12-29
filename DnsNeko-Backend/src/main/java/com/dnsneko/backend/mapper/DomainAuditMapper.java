package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.DomainAudit;
import org.apache.ibatis.annotations.Mapper;

/**
 * 域名审核Mapper接口
 */
@Mapper
public interface DomainAuditMapper extends BaseMapper<DomainAudit> {
}
