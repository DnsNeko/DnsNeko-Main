package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.UserRestriction;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户功能限制Mapper接口
 */
@Mapper
public interface UserRestrictionMapper extends BaseMapper<UserRestriction> {
}
