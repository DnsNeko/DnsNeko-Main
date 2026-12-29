package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.DnsLocationStat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;

import java.util.List;

@Mapper
public interface DnsLocationStatMapper extends BaseMapper<DnsLocationStat> {

    @Insert("""
            <script>
            INSERT INTO dns_location_stat (
                id, task_id, location_key, country, province, city, district, isp, location_label,
                longitude, latitude, ip_count, domain_count, domain_samples,
                website_record_count, mail_record_count, txt_record_count, ns_record_count, other_record_count,
                created_at, updated_at
            ) VALUES
            <foreach collection='items' item='item' separator=','>
                (
                    #{item.id}, #{item.taskId}, #{item.locationKey}, #{item.country}, #{item.province}, #{item.city}, #{item.district}, #{item.isp}, #{item.locationLabel},
                    #{item.longitude}, #{item.latitude}, #{item.ipCount}, #{item.domainCount}, #{item.domainSamples},
                    #{item.websiteRecordCount}, #{item.mailRecordCount}, #{item.txtRecordCount}, #{item.nsRecordCount}, #{item.otherRecordCount},
                    #{item.createdAt}, #{item.updatedAt}
                )
            </foreach>
            </script>
            """)
    int insertBatch(@Param("items") List<DnsLocationStat> items);

    @Delete("""
            DELETE FROM dns_location_stat
            WHERE task_id <> #{taskId}
            """)
    int deleteByTaskIdNot(@Param("taskId") Long taskId);
}
