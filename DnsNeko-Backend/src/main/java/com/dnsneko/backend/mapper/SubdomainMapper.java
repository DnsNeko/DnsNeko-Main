package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.Subdomain;
import org.apache.ibatis.annotations.Mapper;

/**
 * 子域名Mapper接口
 */
@Mapper
public interface SubdomainMapper extends BaseMapper<Subdomain> {
}
