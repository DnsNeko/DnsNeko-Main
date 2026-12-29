package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.ContentScanRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ContentScanRecordMapper extends BaseMapper<ContentScanRecord> {

    @Select("""
            SELECT
                COUNT(DISTINCT subdomain_id) AS recentScannedDomainCount,
                COALESCE(SUM(COALESCE(page_count, 1)), 0) AS recentScannedPageCount,
                COALESCE(SUM(CASE WHEN scan_result = 0 THEN 1 ELSE 0 END), 0) AS recentPassCount,
                COALESCE(SUM(CASE WHEN scan_result IN (2, 3) THEN 1 ELSE 0 END), 0) AS recentErrorCount,
                COALESCE(SUM(CASE WHEN scan_result = 1 THEN 1 ELSE 0 END), 0) AS recentSuspiciousCount,
                COALESCE(SUM(CASE WHEN scan_result = 4 THEN 1 ELSE 0 END), 0) AS recentViolationCount,
                COALESCE(SUM(COALESCE(traffic_bytes, 0)), 0) AS recentTrafficBytes
            FROM content_scan_record
            WHERE scan_time >= #{fromTime}
              AND scan_time < #{toTime}
            """)
    Map<String, Object> aggregateStatusSummary(@Param("fromTime") LocalDateTime fromTime,
                                               @Param("toTime") LocalDateTime toTime);

    @Select("""
            SELECT
                DATE(scan_time) AS statDate,
                COUNT(DISTINCT subdomain_id) AS domainCount,
                COUNT(*) AS pageCount,
                COALESCE(SUM(CASE WHEN scan_result = 0 THEN 1 ELSE 0 END), 0) AS passCount,
                COALESCE(SUM(CASE WHEN scan_result IN (2, 3) THEN 1 ELSE 0 END), 0) AS errorCount,
                COALESCE(SUM(CASE WHEN scan_result = 1 THEN 1 ELSE 0 END), 0) AS suspiciousCount,
                COALESCE(SUM(CASE WHEN scan_result = 4 THEN 1 ELSE 0 END), 0) AS violationCount,
                COALESCE(SUM(COALESCE(traffic_bytes, 0)), 0) AS trafficBytes
            FROM content_scan_record
            WHERE scan_time >= #{fromTime}
              AND scan_time < #{toTime}
            GROUP BY DATE(scan_time)
            ORDER BY DATE(scan_time)
            """)
    List<Map<String, Object>> aggregateDailyStatistics(@Param("fromTime") LocalDateTime fromTime,
                                                       @Param("toTime") LocalDateTime toTime);
}
