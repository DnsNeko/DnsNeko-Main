package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.RootDomain;
import org.apache.ibatis.annotations.Mapper;

/**
 * 根域名Mapper接口
 */
@Mapper
public interface RootDomainMapper extends BaseMapper<RootDomain> {
}
