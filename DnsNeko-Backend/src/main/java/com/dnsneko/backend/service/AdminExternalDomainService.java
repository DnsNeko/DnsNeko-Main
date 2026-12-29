package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dnsneko.backend.constant.DomainStatusConstants;
import com.dnsneko.backend.dto.DomainStatusRequest;
import com.dnsneko.backend.entity.ExternalDomain;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.entity.User;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.ExternalDomainMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.mapper.UserMapper;
import com.dnsneko.backend.vo.AdminExternalDomainDetailVO;
import com.dnsneko.backend.vo.AdminExternalDomainVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminExternalDomainService {

    private final ExternalDomainMapper externalDomainMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final UserMapper userMapper;
    private final ExternalDomainSyncService externalDomainSyncService;
    private final ExternalDomainNsService externalDomainNsService;
    private final ExternalDomainService externalDomainService;
    private final NotificationService notificationService;
    private final ExternalDomainCacheService externalDomainCacheService;
    private final DnsApiCacheService dnsApiCacheService;

    public IPage<AdminExternalDomainVO> list(Integer page, Integer size, String keyword, Integer status) {
        return externalDomainCacheService.getAdminDomainList(page, size, keyword, status,
                () -> loadList(page, size, keyword, status));
    }

    private IPage<AdminExternalDomainVO> loadList(Integer page, Integer size, String keyword, Integer status) {
        Page<ExternalDomain> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<ExternalDomain> query = new LambdaQueryWrapper<>();
        if (status != null) {
            query.eq(ExternalDomain::getStatus, status);
        }
        if (keyword != null && !keyword.isEmpty()) {
            query.like(ExternalDomain::getDomain, keyword);
        }
        query.orderByDesc(ExternalDomain::getId);
        IPage<ExternalDomain> pageResult = externalDomainMapper.selectPage(pageParam, query);
        Map<Long, Long> recordCountMap = countRecords(pageResult.getRecords().stream()
                .map(ExternalDomain::getId)
                .toList());
        return pageResult.convert(item -> {
            AdminExternalDomainVO vo = new AdminExternalDomainVO();
            vo.setId(item.getId());
            vo.setUserId(item.getUserId());
            vo.setDomain(item.getDomain());
            vo.setStatus(item.getStatus());
            vo.setNsStatus(item.getNsStatus());
            vo.setNotice(item.getNotice());
            vo.setUserRemark(item.getUserRemark());
            vo.setCreatedAt(item.getCreatedAt());
            vo.setRecordCount(recordCountMap.getOrDefault(item.getId(), 0L).intValue());
            User user = userMapper.selectById(item.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setEmail(user.getEmail());
            }
            return vo;
        });
    }

    private Map<Long, Long> countRecords(java.util.List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<ExternalDnsRecord> q = new QueryWrapper<>();
        q.select("external_domain_id", "COUNT(*) AS count")
                .in("external_domain_id", ids)
                .eq("deleted", 0)
                .groupBy("external_domain_id");
        return externalDnsRecordMapper.selectMaps(q).stream()
                .collect(Collectors.toMap(
                        row -> Long.parseLong(String.valueOf(row.get("external_domain_id"))),
                        row -> Long.parseLong(String.valueOf(row.get("count"))),
                        (a, b) -> a
                ));
    }

    public AdminExternalDomainDetailVO getDetail(Long id) {
        return externalDomainCacheService.getAdminDomainDetail(id, () -> loadDetail(id));
    }

    private AdminExternalDomainDetailVO loadDetail(Long id) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        AdminExternalDomainDetailVO vo = new AdminExternalDomainDetailVO();
        vo.setId(domain.getId());
        vo.setDomain(domain.getDomain());
        vo.setFullDomain(domain.getDomain());
        vo.setStatus(domain.getStatus());
        vo.setNsStatus(domain.getNsStatus());
        vo.setNotice(domain.getNotice());
        vo.setProviderCapabilitySnapshot(externalDomainSyncService.buildCapabilityRootDomain().getProviderCapabilitySnapshot());
        vo.setCreatedAt(domain.getCreatedAt());
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, DomainStatusRequest request) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        int oldStatus = domain.getStatus() != null ? domain.getStatus() : DomainStatusConstants.NORMAL;
        int newStatus = request.getStatus();
        boolean statusChanged = oldStatus != newStatus;
        boolean shouldRestoreResolution = false;

        if (statusChanged) {
            if (newStatus == DomainStatusConstants.FROZEN || newStatus == DomainStatusConstants.BANNED) {
                externalDomainSyncService.suspendResolution(domain);
            } else if ((oldStatus == DomainStatusConstants.FROZEN || oldStatus == DomainStatusConstants.BANNED)
                    && (newStatus == DomainStatusConstants.NORMAL || newStatus == DomainStatusConstants.FORBIDDEN)) {
                shouldRestoreResolution = true;
            }
        }

        domain.setStatus(newStatus);
        if (request.getNotice() != null) {
            domain.setNotice(request.getNotice());
        }
        externalDomainMapper.updateById(domain);

        if (statusChanged) {
            dnsApiCacheService.evictDnsDataCaches();
        } else {
            externalDomainCacheService.evictAfterDomainMutation(domain.getId(), domain.getUserId(), domain.getDomain());
        }

        if (shouldRestoreResolution) {
            externalDomainSyncService.restoreResolution(domain);
            externalDomainNsService.refreshNsStatus(domain);
        }

        if (!statusChanged) {
            return;
        }

        String statusText = statusText(newStatus);
        String noticeBlock = noticeBlock(domain.getNotice());
        if (newStatus == DomainStatusConstants.FORBIDDEN) {
            notificationService.notifyUserByTemplate(domain.getUserId(), "domain_forbidden_notice",
                    Map.of("domain", domain.getDomain(), "statusText", statusText, "noticeBlock", noticeBlock),
                    "domain_forbidden_notice");
        } else if (newStatus == DomainStatusConstants.FROZEN || newStatus == DomainStatusConstants.BANNED) {
            notificationService.notifyUserByTemplate(domain.getUserId(), "domain_status_abnormal",
                    Map.of("domain", domain.getDomain(), "statusText", statusText, "noticeBlock", noticeBlock),
                    "domain_status_abnormal");
        } else {
            notificationService.notifyUserByTemplate(domain.getUserId(), "domain_status_restore",
                    Map.of("domain", domain.getDomain(), "statusText", statusText, "noticeBlock", noticeBlock),
                    "domain_status_restore");
        }
    }

    public void delete(Long id) {
        externalDomainService.deleteDomainByAdmin(id);
    }

    public void refreshNs(Long id) {
        ExternalDomain domain = externalDomainMapper.selectById(id);
        if (domain == null) {
            throw new BusinessException(404, "域名不存在");
        }
        externalDomainNsService.refreshNsStatus(domain);
    }

    private String statusText(int status) {
        return switch (status) {
            case DomainStatusConstants.NORMAL -> "正常";
            case DomainStatusConstants.FORBIDDEN -> "禁止操作";
            case DomainStatusConstants.FROZEN -> "冻结";
            case DomainStatusConstants.BANNED -> "封禁";
            default -> "未知";
        };
    }

    private String noticeBlock(String notice) {
        if (notice == null || notice.isBlank()) {
            return "";
        }
        return "提示：" + notice;
    }
}
