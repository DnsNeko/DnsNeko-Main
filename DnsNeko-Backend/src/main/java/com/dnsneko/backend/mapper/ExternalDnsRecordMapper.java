package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ExternalDnsRecordMapper extends BaseMapper<ExternalDnsRecord> {
}
