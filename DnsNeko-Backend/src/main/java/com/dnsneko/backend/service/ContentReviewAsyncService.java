package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.entity.ContentScanHit;
import com.dnsneko.backend.entity.ContentScanRecord;
import com.dnsneko.backend.mapper.ContentScanHitMapper;
import com.dnsneko.backend.mapper.ContentScanRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ContentReviewAsyncService {

    private final ContentScanRecordMapper contentScanRecordMapper;
    private final ContentScanHitMapper contentScanHitMapper;

    @Async("notificationExecutor")
    @Transactional(rollbackFor = Exception.class)
    public void cleanupPassRecords(Long subdomainId, int retention) {
        if (subdomainId == null || retention < 0) {
            return;
        }
        List<ContentScanRecord> passRecords = contentScanRecordMapper.selectList(new LambdaQueryWrapper<ContentScanRecord>()
                .eq(ContentScanRecord::getSubdomainId, subdomainId)
                .eq(ContentScanRecord::getScanResult, 0)
                .orderByDesc(ContentScanRecord::getScanTime));
        if (passRecords.size() <= retention) {
            return;
        }
        for (ContentScanRecord record : passRecords.subList(retention, passRecords.size())) {
            contentScanRecordMapper.deleteById(record.getId());
            contentScanHitMapper.delete(new LambdaQueryWrapper<ContentScanHit>()
                    .eq(ContentScanHit::getScanRecordId, record.getId()));
        }
    }
}
