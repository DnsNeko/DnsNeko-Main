package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.DnsRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * DNS记录Mapper接口
 */
@Mapper
public interface DnsRecordMapper extends BaseMapper<DnsRecord> {
}
