package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.UserDnsApiKey;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserDnsApiKeyMapper extends BaseMapper<UserDnsApiKey> {
}
