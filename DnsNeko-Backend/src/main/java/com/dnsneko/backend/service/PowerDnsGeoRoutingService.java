package com.dnsneko.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dnsneko.backend.entity.DnsRecord;
import com.dnsneko.backend.entity.ExternalDnsRecord;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.mapper.DnsRecordMapper;
import com.dnsneko.backend.mapper.ExternalDnsRecordMapper;
import com.dnsneko.backend.service.EAliasResolutionService.ResolvedAddresses;
import com.dnsneko.backend.util.EAliasUtil;
import com.dnsneko.backend.util.PowerDnsGeoLineUtil;
import com.dnsneko.backend.util.PowerDnsGeoLineUtil.GeoRouteEntry;
import com.dnsneko.backend.util.PowerDnsLuaUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PowerDnsGeoRoutingService {

    private final PowerDnsService powerDnsService;
    private final DnsRecordMapper dnsRecordMapper;
    private final ExternalDnsRecordMapper externalDnsRecordMapper;
    private final EAliasResolutionService eAliasResolutionService;

    public GeoSyncResult syncInternalGroup(String accessKey, String secretKey, String domainName, String fullRr,
                                           Long subdomainId, String hostRecord, String recordType,
                                           DnsRecord pending, Long excludeRecordId,
                                           String previousHost, String previousType) throws Exception {
        List<DnsRecord> siblings = loadInternalSiblings(subdomainId, hostRecord, recordType, pending, excludeRecordId);
        PowerDnsLuaUtil.LuaPreservationContext preservedEaliasLua = buildPreservedEaliasContextInternal(subdomainId, hostRecord);
        GeoSyncResult result = applyGroup(accessKey, secretKey, domainName, fullRr, recordType, toEntries(siblings), preservedEaliasLua);
        String previousUpstreamId = null;
        if (previousHost != null && previousType != null
                && (!Objects.equals(previousHost, hostRecord) || !Objects.equals(previousType, recordType))) {
            String previousRr = buildInternalRr(previousHost, domainName, fullRr, hostRecord);
            List<DnsRecord> previousSiblings = loadInternalSiblings(subdomainId, previousHost, previousType, null, pending != null ? pending.getId() : excludeRecordId);
            PowerDnsLuaUtil.LuaPreservationContext previousPreserved = buildPreservedEaliasContextInternal(subdomainId, previousHost);
            GeoSyncResult previousResult = applyGroup(accessKey, secretKey, domainName, previousRr, previousType, toEntries(previousSiblings), previousPreserved);
            previousUpstreamId = previousResult.upstreamId();
        }
        return new GeoSyncResult(result.upstreamId(), new HashMap<>(), previousUpstreamId);
    }

    public GeoSyncResult syncExternalGroup(String accessKey, String secretKey, String domainName, String rr,
                                           Long externalDomainId, String hostRecord, String recordType,
                                           ExternalDnsRecord pending, Long excludeRecordId,
                                           String previousHost, String previousType) throws Exception {
        List<ExternalDnsRecord> siblings = loadExternalSiblings(externalDomainId, hostRecord, recordType, pending, excludeRecordId);
        PowerDnsLuaUtil.LuaPreservationContext preservedEaliasLua = buildPreservedEaliasContextExternal(externalDomainId, hostRecord);
        GeoSyncResult result = applyGroup(accessKey, secretKey, domainName, rr, recordType, toExternalEntries(siblings), preservedEaliasLua);
        String previousUpstreamId = null;
        if (previousHost != null && previousType != null
                && (!Objects.equals(previousHost, hostRecord) || !Objects.equals(previousType, recordType))) {
            String previousRr = "@".equals(previousHost) ? "@" : previousHost;
            List<ExternalDnsRecord> previousSiblings = loadExternalSiblings(externalDomainId, previousHost, previousType, null, pending != null ? pending.getId() : excludeRecordId);
            PowerDnsLuaUtil.LuaPreservationContext previousPreserved = buildPreservedEaliasContextExternal(externalDomainId, previousHost);
            GeoSyncResult previousResult = applyGroup(accessKey, secretKey, domainName, previousRr, previousType, toExternalEntries(previousSiblings), previousPreserved);
            previousUpstreamId = previousResult.upstreamId();
        }
        return new GeoSyncResult(result.upstreamId(), new HashMap<>(), previousUpstreamId);
    }

    private GeoSyncResult applyGroup(String accessKey, String secretKey, String domainName, String rr,
                                     String recordType, List<GeoRouteEntry> entries,
                                     PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        PowerDnsLuaUtil.LuaPreservationContext preserved = preservationContext == null
                ? PowerDnsLuaUtil.LuaPreservationContext.empty()
                : preservationContext;
        if (entries.isEmpty()) {
            powerDnsService.cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, recordType, preserved);
            return new GeoSyncResult(null, new HashMap<>());
        }

        List<GeoRouteEntry> enabledEntries = entries.stream()
                .filter(GeoRouteEntry::enabled)
                .toList();
        if (enabledEntries.isEmpty()) {
            powerDnsService.cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, recordType, preserved);
            return new GeoSyncResult(null, new HashMap<>());
        }

        long ttl = resolveTtl(entries);

        // NS：始终写入普通多值 NS RRset，禁用线路/LUA；操作后会清掉既有 LUA NS
        if ("NS".equalsIgnoreCase(recordType)) {
            return applyPlainNsGroup(accessKey, secretKey, domainName, rr, enabledEntries, ttl, preserved);
        }

        List<GeoRouteEntry> normalizedEntries = PowerDnsGeoLineUtil.mergeRecordSetWithSingles(enabledEntries);
        if (PowerDnsGeoLineUtil.canUsePlainSingleRecord(normalizedEntries)) {
            GeoRouteEntry only = normalizedEntries.get(0);
            String content = formatPlainContent(recordType, only.values().get(0), only.priority());
            powerDnsService.replacePlainRecord(accessKey, secretKey, domainName, rr, recordType, content, ttl, preserved);
            String upstreamId = powerDnsService.buildPlainUpstreamId(domainName, rr, recordType, content);
            return new GeoSyncResult(upstreamId, new HashMap<>());
        }

        if (PowerDnsGeoLineUtil.canUsePlainRecordSet(normalizedEntries)) {
            GeoRouteEntry only = normalizedEntries.get(0);
            String luaContent = PowerDnsLuaUtil.buildLuaContent(
                    recordType, only.values(), only.loadBalance(), only.healthCheckEnabled(), only.healthCheckPort());
            powerDnsService.replaceLuaRecord(accessKey, secretKey, domainName, rr, luaContent, ttl, preserved);
            String upstreamId = powerDnsService.buildLuaUpstreamId(domainName, rr, luaContent);
            return new GeoSyncResult(upstreamId, new HashMap<>());
        }

        if (PowerDnsGeoLineUtil.canUseMergedDefaultLoadBalance(enabledEntries)) {
            GeoRouteEntry merged = PowerDnsGeoLineUtil.mergeDefaultLineSingles(recordType, enabledEntries);
            String luaContent = PowerDnsLuaUtil.buildLuaContent(
                    recordType, merged.values(), merged.loadBalance(), merged.healthCheckEnabled(), merged.healthCheckPort());
            powerDnsService.replaceLuaRecord(accessKey, secretKey, domainName, rr, luaContent, ttl, preserved);
            String upstreamId = powerDnsService.buildLuaUpstreamId(domainName, rr, luaContent);
            return new GeoSyncResult(upstreamId, new HashMap<>());
        }

        if (PowerDnsGeoLineUtil.canUseCompositeDefaultLineReturn(enabledEntries)) {
            String luaContent = PowerDnsGeoLineUtil.buildCompositeDefaultLuaContent(recordType, enabledEntries);
            powerDnsService.replaceLuaRecord(accessKey, secretKey, domainName, rr, luaContent, ttl, preserved);
            String upstreamId = powerDnsService.buildLuaUpstreamId(domainName, rr, luaContent);
            return new GeoSyncResult(upstreamId, new HashMap<>());
        }

        if (!PowerDnsGeoLineUtil.needsGeoRouting(normalizedEntries)) {
            throw BusinessException.keyed(500, "dns.geo.sync_failed");
        }

        String luaContent = PowerDnsGeoLineUtil.buildGeoLuaContent(recordType, entries);
        powerDnsService.replaceGeoLuaRecord(accessKey, secretKey, domainName, rr, recordType, luaContent, ttl, preserved);
        String upstreamId = PowerDnsGeoLineUtil.buildGeoUpstreamId(
                powerDnsService.buildFullName(domainName, rr), recordType);
        return new GeoSyncResult(upstreamId, Map.of());
    }

    public void updateInternalSiblingUpstreamIds(Long subdomainId, String hostRecord, String recordType,
                                                 String upstreamId, Long excludeRecordId) {
        LambdaQueryWrapper<DnsRecord> query = new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, hostRecord)
                .eq(DnsRecord::getRecordType, recordType)
                .eq(DnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId);
        List<DnsRecord> siblings = dnsRecordMapper.selectList(query);
        for (DnsRecord sibling : siblings) {
            if (EAliasUtil.isEAliasType(sibling.getRecordType())) {
                continue;
            }
            writeUpstreamRecordId(sibling.getId(), upstreamId);
        }
        if ("NS".equalsIgnoreCase(recordType)) {
            normalizeInternalNsLocalFields(subdomainId, hostRecord, excludeRecordId);
        }
    }

    public void updateExternalSiblingUpstreamIds(Long externalDomainId, String hostRecord, String recordType,
                                                 String upstreamId, Long excludeRecordId) {
        LambdaQueryWrapper<ExternalDnsRecord> query = new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .eq(ExternalDnsRecord::getHostRecord, hostRecord)
                .eq(ExternalDnsRecord::getRecordType, recordType)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, ExternalDnsRecord::getId, excludeRecordId);
        List<ExternalDnsRecord> siblings = externalDnsRecordMapper.selectList(query);
        for (ExternalDnsRecord sibling : siblings) {
            if (EAliasUtil.isEAliasType(sibling.getRecordType())) {
                continue;
            }
            writeExternalUpstreamRecordId(sibling.getId(), upstreamId);
        }
        if ("NS".equalsIgnoreCase(recordType)) {
            normalizeExternalNsLocalFields(externalDomainId, hostRecord, excludeRecordId);
        }
    }

    private void writeUpstreamRecordId(Long recordId, String upstreamId) {
        if (upstreamId == null) {
            dnsRecordMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<DnsRecord>()
                    .eq(DnsRecord::getId, recordId)
                    .set(DnsRecord::getUpstreamRecordId, null));
            return;
        }
        DnsRecord update = new DnsRecord();
        update.setId(recordId);
        update.setUpstreamRecordId(upstreamId);
        dnsRecordMapper.updateById(update);
    }

    private void writeExternalUpstreamRecordId(Long recordId, String upstreamId) {
        if (upstreamId == null) {
            externalDnsRecordMapper.update(null,
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ExternalDnsRecord>()
                            .eq(ExternalDnsRecord::getId, recordId)
                            .set(ExternalDnsRecord::getUpstreamRecordId, null));
            return;
        }
        ExternalDnsRecord update = new ExternalDnsRecord();
        update.setId(recordId);
        update.setUpstreamRecordId(upstreamId);
        externalDnsRecordMapper.updateById(update);
    }

    public boolean supportsGeoRoutingRecord(String recordType) {
        return PowerDnsGeoLineUtil.isSupportedGeoRecordType(recordType);
    }

    /**
     * NS 记录同步为上游普通 NS RRset（单条或多条单值），清理同主机 LUA NS。
     */
    private GeoSyncResult applyPlainNsGroup(String accessKey, String secretKey, String domainName, String rr,
                                            List<GeoRouteEntry> enabledEntries, long ttl,
                                            PowerDnsLuaUtil.LuaPreservationContext preserved) throws Exception {
        List<String> contents = new ArrayList<>();
        for (GeoRouteEntry entry : enabledEntries) {
            if (entry.values() == null) {
                continue;
            }
            for (String value : entry.values()) {
                if (value == null || value.isBlank()) {
                    continue;
                }
                contents.add(formatPlainContent("NS", value.trim(), entry.priority()));
            }
        }
        if (contents.isEmpty()) {
            powerDnsService.cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, "NS", preserved);
            return new GeoSyncResult(null, new HashMap<>());
        }
        powerDnsService.replacePlainRecords(accessKey, secretKey, domainName, rr, "NS", contents, ttl, preserved);
        String upstreamId = powerDnsService.buildPlainUpstreamId(domainName, rr, "NS", contents.get(0));
        return new GeoSyncResult(upstreamId, new HashMap<>());
    }

    /**
     * NS 禁用线路：将同主机 NS 兄弟记录的线路统一为 default，并尽量降级旧记录集模式。
     */
    public void normalizeInternalNsLocalFields(Long subdomainId, String hostRecord, Long excludeRecordId) {
        if (subdomainId == null || hostRecord == null) {
            return;
        }
        List<DnsRecord> siblings = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, hostRecord)
                .eq(DnsRecord::getRecordType, "NS")
                .eq(DnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId));
        for (DnsRecord sibling : siblings) {
            normalizeNsLocalFields(sibling);
        }
    }

    public void normalizeExternalNsLocalFields(Long externalDomainId, String hostRecord, Long excludeRecordId) {
        if (externalDomainId == null || hostRecord == null) {
            return;
        }
        List<ExternalDnsRecord> siblings = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .eq(ExternalDnsRecord::getHostRecord, hostRecord)
                .eq(ExternalDnsRecord::getRecordType, "NS")
                .eq(ExternalDnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, ExternalDnsRecord::getId, excludeRecordId));
        for (ExternalDnsRecord sibling : siblings) {
            normalizeNsLocalFields(sibling);
        }
    }

    private void normalizeNsLocalFields(DnsRecord record) {
        boolean needUpdate = false;
        if (!PowerDnsGeoLineUtil.isDefaultLine(record.getLine())) {
            record.setLine("default");
            needUpdate = true;
        }
        if (record.getRecordMode() != null && record.getRecordMode() == 1) {
            List<String> values = PowerDnsLuaUtil.splitMultiValues(record.getRecordValue());
            if (values.size() <= 1) {
                record.setRecordMode(0);
                if (!values.isEmpty()) {
                    record.setRecordValue(values.get(0));
                }
                record.setLoadBalance(null);
                record.setHealthCheckEnabled(0);
                record.setHealthCheckPort(null);
                needUpdate = true;
            }
        }
        if (needUpdate) {
            dnsRecordMapper.updateById(record);
        }
    }

    private void normalizeNsLocalFields(ExternalDnsRecord record) {
        boolean needUpdate = false;
        if (!PowerDnsGeoLineUtil.isDefaultLine(record.getLine())) {
            record.setLine("default");
            needUpdate = true;
        }
        if (record.getRecordMode() != null && record.getRecordMode() == 1) {
            List<String> values = PowerDnsLuaUtil.splitMultiValues(record.getRecordValue());
            if (values.size() <= 1) {
                record.setRecordMode(0);
                if (!values.isEmpty()) {
                    record.setRecordValue(values.get(0));
                }
                record.setLoadBalance(null);
                record.setHealthCheckEnabled(0);
                record.setHealthCheckPort(null);
                needUpdate = true;
            }
        }
        if (needUpdate) {
            externalDnsRecordMapper.updateById(record);
        }
    }

    private List<DnsRecord> loadInternalSiblings(Long subdomainId, String hostRecord, String recordType,
                                                 DnsRecord pending, Long excludeRecordId) {
        LambdaQueryWrapper<DnsRecord> query = new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, hostRecord)
                .eq(DnsRecord::getRecordType, recordType)
                .eq(DnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, DnsRecord::getId, excludeRecordId);
        List<DnsRecord> records = new ArrayList<>(dnsRecordMapper.selectList(query));
        if (pending != null) {
            records.removeIf(item -> pending.getId() != null && pending.getId().equals(item.getId()));
            records.add(pending);
        }
        return records.stream()
                .filter(item -> !EAliasUtil.isEAliasType(item.getRecordType()))
                .toList();
    }

    private List<ExternalDnsRecord> loadExternalSiblings(Long externalDomainId, String hostRecord, String recordType,
                                                         ExternalDnsRecord pending, Long excludeRecordId) {
        LambdaQueryWrapper<ExternalDnsRecord> query = new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .eq(ExternalDnsRecord::getHostRecord, hostRecord)
                .eq(ExternalDnsRecord::getRecordType, recordType)
                .eq(ExternalDnsRecord::getDeleted, 0)
                .ne(excludeRecordId != null, ExternalDnsRecord::getId, excludeRecordId);
        List<ExternalDnsRecord> records = new ArrayList<>(externalDnsRecordMapper.selectList(query));
        if (pending != null) {
            records.removeIf(item -> pending.getId() != null && pending.getId().equals(item.getId()));
            records.add(pending);
        }
        return records.stream()
                .filter(item -> !EAliasUtil.isEAliasType(item.getRecordType()))
                .toList();
    }

    private List<GeoRouteEntry> toEntries(List<DnsRecord> records) {
        List<GeoRouteEntry> entries = new ArrayList<>();
        for (DnsRecord record : records) {
            entries.add(toEntry(record));
        }
        return entries;
    }

    private List<GeoRouteEntry> toExternalEntries(List<ExternalDnsRecord> records) {
        List<GeoRouteEntry> entries = new ArrayList<>();
        for (ExternalDnsRecord record : records) {
            entries.add(toEntry(record));
        }
        return entries;
    }

    private GeoRouteEntry toEntry(DnsRecord record) {
        boolean recordSet = record.getRecordMode() != null && record.getRecordMode() == 1;
        List<String> values = recordSet
                ? PowerDnsLuaUtil.splitMultiValues(record.getRecordValue())
                : List.of(record.getRecordValue());
        return new GeoRouteEntry(
                record.getLine(),
                recordSet,
                values,
                record.getLoadBalance(),
                record.getHealthCheckEnabled() != null && record.getHealthCheckEnabled() == 1,
                record.getHealthCheckPort(),
                record.getStatus() == null || record.getStatus() == 1,
                record.getPriority(),
                record.getTtl()
        );
    }

    private GeoRouteEntry toEntry(ExternalDnsRecord record) {
        boolean recordSet = record.getRecordMode() != null && record.getRecordMode() == 1;
        List<String> values = recordSet
                ? PowerDnsLuaUtil.splitMultiValues(record.getRecordValue())
                : List.of(record.getRecordValue());
        return new GeoRouteEntry(
                record.getLine(),
                recordSet,
                values,
                record.getLoadBalance(),
                record.getHealthCheckEnabled() != null && record.getHealthCheckEnabled() == 1,
                record.getHealthCheckPort(),
                record.getStatus() == null || record.getStatus() == 1,
                record.getPriority(),
                record.getTtl()
        );
    }

    private long resolveTtl(List<GeoRouteEntry> entries) {
        return entries.stream()
                .filter(GeoRouteEntry::enabled)
                .map(GeoRouteEntry::ttl)
                .filter(Objects::nonNull)
                .mapToLong(Integer::longValue)
                .min()
                .orElse(600L);
    }

    private String formatPlainContent(String recordType, String value, Integer priority) {
        return powerDnsService.formatRecordContent(recordType, value, priority);
    }

    private String buildInternalRr(String previousHost, String domainName, String currentFullRr, String currentHost) {
        if ("@".equals(previousHost)) {
            if ("@".equals(currentHost)) {
                return currentFullRr;
            }
            String prefix = currentHost + ".";
            if (currentFullRr.startsWith(prefix)) {
                return currentFullRr.substring(prefix.length());
            }
            return currentFullRr;
        }
        if (currentHost.equals(previousHost)) {
            return currentFullRr;
        }
        String suffix = currentFullRr.substring(currentHost.length());
        return previousHost + suffix;
    }

    private PowerDnsLuaUtil.LuaPreservationContext buildPreservedEaliasContextInternal(Long subdomainId, String hostRecord) {
        if (subdomainId == null || hostRecord == null) {
            return PowerDnsLuaUtil.LuaPreservationContext.empty();
        }
        List<DnsRecord> ealiasRecords = dnsRecordMapper.selectList(new LambdaQueryWrapper<DnsRecord>()
                .eq(DnsRecord::getSubdomainId, subdomainId)
                .eq(DnsRecord::getHostRecord, hostRecord)
                .eq(DnsRecord::getRecordType, EAliasUtil.RECORD_TYPE)
                .eq(DnsRecord::getDeleted, 0));
        return buildPreservedEaliasContext(ealiasRecords.stream()
                .map(DnsRecord::getRecordValue)
                .toList());
    }

    private PowerDnsLuaUtil.LuaPreservationContext buildPreservedEaliasContextExternal(Long externalDomainId, String hostRecord) {
        if (externalDomainId == null || hostRecord == null) {
            return PowerDnsLuaUtil.LuaPreservationContext.empty();
        }
        List<ExternalDnsRecord> ealiasRecords = externalDnsRecordMapper.selectList(new LambdaQueryWrapper<ExternalDnsRecord>()
                .eq(ExternalDnsRecord::getExternalDomainId, externalDomainId)
                .eq(ExternalDnsRecord::getHostRecord, hostRecord)
                .eq(ExternalDnsRecord::getRecordType, EAliasUtil.RECORD_TYPE)
                .eq(ExternalDnsRecord::getDeleted, 0));
        return buildPreservedEaliasContext(ealiasRecords.stream()
                .map(ExternalDnsRecord::getRecordValue)
                .toList());
    }

    private PowerDnsLuaUtil.LuaPreservationContext buildPreservedEaliasContext(List<String> ealiasTargets) {
        if (ealiasTargets == null || ealiasTargets.isEmpty()) {
            return PowerDnsLuaUtil.LuaPreservationContext.empty();
        }
        Set<String> exactContents = new HashSet<>();
        Set<String> logicalTypes = new HashSet<>(List.of("A", "AAAA"));
        Map<String, Set<String>> valueSetsByType = new HashMap<>();
        for (String target : ealiasTargets) {
            if (target == null || target.isBlank()) {
                continue;
            }
            try {
                ResolvedAddresses resolved = eAliasResolutionService.resolveTarget(target);
                if (resolved.ipv4() != null && !resolved.ipv4().isEmpty()) {
                    exactContents.add(PowerDnsLuaUtil.buildEAliasLuaContent("A", resolved.ipv4()));
                    valueSetsByType.computeIfAbsent("A", key -> new HashSet<>()).addAll(resolved.ipv4());
                }
                if (resolved.ipv6() != null && !resolved.ipv6().isEmpty()) {
                    exactContents.add(PowerDnsLuaUtil.buildEAliasLuaContent("AAAA", resolved.ipv6()));
                    valueSetsByType.computeIfAbsent("AAAA", key -> new HashSet<>()).addAll(resolved.ipv6());
                }
            } catch (Exception e) {
                log.warn("无法解析 E-ALIAS 目标 {}，将按类型保留现有 LUA: {}", target, e.getMessage());
            }
        }
        return new PowerDnsLuaUtil.LuaPreservationContext(exactContents, logicalTypes, valueSetsByType);
    }

    public record GeoSyncResult(String upstreamId, Map<Long, String> siblingUpstreamIds, String previousUpstreamId) {
        public GeoSyncResult(String upstreamId, Map<Long, String> siblingUpstreamIds) {
            this(upstreamId, siblingUpstreamIds, null);
        }

        public GeoSyncResult {
            siblingUpstreamIds = siblingUpstreamIds == null ? new HashMap<>() : new HashMap<>(siblingUpstreamIds);
        }
    }
}
