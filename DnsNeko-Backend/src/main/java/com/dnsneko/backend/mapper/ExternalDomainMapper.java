package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.ExternalDomain;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExternalDomainMapper extends BaseMapper<ExternalDomain> {
}
