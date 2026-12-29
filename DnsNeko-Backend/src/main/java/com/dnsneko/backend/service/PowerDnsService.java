package com.dnsneko.backend.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dnsneko.backend.exception.BusinessException;
import com.dnsneko.backend.util.PowerDnsGeoLineUtil;
import com.dnsneko.backend.util.PowerDnsLuaUtil;
import com.dnsneko.backend.vo.DnsLineOptionVO;
import com.dnsneko.backend.vo.DnsProviderCapabilitiesVO;
import com.dnsneko.backend.vo.GeoLineOptionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PowerDnsService {

    private final PowerDnsGeoLineCatalog powerDnsGeoLineCatalog;
    private HttpRequest createRequest(String url, String accessKey, String secretKey) {
        String baseUrl = accessKey;
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return HttpRequest.get(baseUrl + url).header("X-API-Key", secretKey).timeout(10000);
    }

    private HttpRequest createPostRequest(String url, String accessKey, String secretKey, String body) {
        String baseUrl = accessKey;
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return HttpRequest.post(baseUrl + url).header("X-API-Key", secretKey).body(body).timeout(10000);
    }

    // PATCH requests are performed using Java 11 HttpClient in patchRrset()

    private HttpRequest createDeleteRequest(String url, String accessKey, String secretKey) {
        String baseUrl = accessKey;
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return HttpRequest.delete(baseUrl + url).header("X-API-Key", secretKey).timeout(10000);
    }

    public void testConnection(String accessKey, String secretKey) throws Exception {
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones", accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                throw new BusinessException("PowerDNS connection failed: " + response.getStatus() + " " + response.body());
            }
        }
    }

    public Object listDomains(String accessKey, String secretKey, Long pageNumber, Long pageSize) throws Exception {
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones", accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                throw new BusinessException("PowerDNS list domains failed: " + response.getStatus());
            }
            JSONArray zones = JSONUtil.parseArray(response.body());
            List<Map<String, Object>> domainList = new ArrayList<>();
            for (int i = 0; i < zones.size(); i++) {
                JSONObject zone = zones.getJSONObject(i);
                String name = zone.getStr("name");
                if (name != null && name.endsWith(".")) {
                    name = name.substring(0, name.length() - 1);
                }
                Map<String, Object> map = new HashMap<>();
                map.put("domainName", name);
                map.put("domainId", name);
                domainList.add(map);
            }
            Map<String, Object> result = new HashMap<>();
            result.put("domains", domainList);
            result.put("total", domainList.size());
            return result;
        }
    }

    public boolean domainExists(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones/" + zoneName, accessKey, secretKey).execute()) {
            return response.getStatus() == 200;
        }
    }

    public void addDomain(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        JSONObject body = new JSONObject();
        body.set("name", zoneName);
        body.set("kind", "Native");
        body.set("nameservers", new JSONArray());
        try (HttpResponse response = createPostRequest("/api/v1/servers/localhost/zones", accessKey, secretKey, body.toString()).execute()) {
            if (response.getStatus() != 201 && response.getStatus() != 204 && response.getStatus() != 200) {
                if (response.body() != null && response.body().contains("Conflict")) {
                    return; // Already exists
                }
                throw new BusinessException("PowerDNS add domain failed: " + response.getStatus() + " " + response.body());
            }
        }
    }

    public DnsProviderCapabilitiesVO describeCapabilities(String accessKey, String secretKey, String domainName) throws Exception {
        if (!domainExists(accessKey, secretKey, domainName)) {
            return null;
        }
        DnsProviderCapabilitiesVO capabilities = new DnsProviderCapabilitiesVO();
        capabilities.setProvider("powerdns");
        capabilities.setDomain(domainName);
        capabilities.setDomainPlanCode("powerdns");
        capabilities.setDomainPlanName("PowerDNS");
        capabilities.setMinTtl(1);
        capabilities.setMaxTtl(864000);
        capabilities.setMaxLoadBalance(100);
        capabilities.setMaxSubdomainLevel(100);
        capabilities.setDefaultTtl(600);
        capabilities.setTtlOptions(Arrays.asList(1, 60, 300, 600, 1800, 3600, 43200, 86400));
        
        List<DnsLineOptionVO> lineOptions = new ArrayList<>();
        for (GeoLineOptionVO geoOption : powerDnsGeoLineCatalog.buildCapabilityLineOptions()) {
            DnsLineOptionVO lineOption = new DnsLineOptionVO();
            lineOption.setLabel(geoOption.getLabelZh());
            lineOption.setValue(geoOption.getValue());
            lineOption.setCategory(geoOption.getCategory());
            lineOption.setAvailable(geoOption.getAvailable());
            lineOptions.add(lineOption);
        }
        capabilities.setLineOptions(lineOptions);
        return capabilities;
    }

    public String findExistingRecordId(String accessKey, String secretKey, String domainName, String rr, String type, String value, String line) throws Exception {
        String zoneName = domainName + ".";
        String fullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;
        
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones/" + zoneName, accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                return null;
            }
            JSONObject zone = JSONUtil.parseObj(response.body());
            JSONArray rrsets = zone.getJSONArray("rrsets");
            if (rrsets == null) return null;
            for (int i = 0; i < rrsets.size(); i++) {
                JSONObject rrset = rrsets.getJSONObject(i);
                if (type.equalsIgnoreCase(rrset.getStr("type")) && fullName.equalsIgnoreCase(rrset.getStr("name"))) {
                    JSONArray records = rrset.getJSONArray("records");
                    if (records != null) {
                        for (int j = 0; j < records.size(); j++) {
                            JSONObject record = records.getJSONObject(j);
                            String recContent = record.getStr("content");
                            if ("TXT".equalsIgnoreCase(type)) {
                                String quoted = quoteTxt(value);
                                if (quoted.equals(recContent)) {
                                    return fullName + "|" + type + "|" + quoted;
                                }
                            } else if (value.equals(recContent)) {
                                return fullName + "|" + type + "|" + value;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    public String addDomainRecord(String accessKey, String secretKey, String domainName, String rr, String type, String value, Long ttl, Integer priority, String line) throws Exception {
        String zoneName = domainName + ".";
        String fullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;

        JSONObject currentRrset = getRrset(accessKey, secretKey, zoneName, fullName, type);
        
        JSONArray records = new JSONArray();
        long finalTtl = ttl;
        if (currentRrset != null) {
            records = currentRrset.getJSONArray("records");
            if (records == null) records = new JSONArray();
            finalTtl = currentRrset.getLong("ttl", ttl);
        }
        
        String recordContent = formatPowerDnsContent(type, value, priority);
        
        // Check if already exists
        boolean exists = false;
        for (int i = 0; i < records.size(); i++) {
            JSONObject rec = records.getJSONObject(i);
            String recContent = rec.getStr("content");
            if (recordContent.equals(recContent)) {
                exists = true;
                break;
            }
        }
        if (!exists) {
            JSONObject newRec = new JSONObject();
            newRec.set("content", recordContent);
            newRec.set("disabled", false);
            records.add(newRec);
        }
        
        patchRrset(accessKey, secretKey, zoneName, fullName, type, finalTtl, records);
        return fullName + "|" + type + "|" + recordContent;
    }

    public String updateDomainRecord(String accessKey, String secretKey, String domainName, String recordId, String rr, String type, String value, Long ttl, Integer priority, String line) throws Exception {
        if (recordId == null || !recordId.contains("|")) {
            return addDomainRecord(accessKey, secretKey, domainName, rr, type, value, ttl, priority, line);
        }
        
        String[] parts = recordId.split("\\|");
        String oldFullName = parts[0];
        String oldType = parts[1];
        String oldValue = parts.length > 2 ? parts[2] : "";
        
        String zoneName = domainName + ".";
        String newFullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;
        
        String newRecordContent = formatPowerDnsContent(type, value, priority);
        
        if (oldFullName.equalsIgnoreCase(newFullName) && oldType.equalsIgnoreCase(type)) {
            // Same RRset
            JSONObject currentRrset = getRrset(accessKey, secretKey, zoneName, newFullName, type);
            JSONArray records = new JSONArray();
            if (currentRrset != null) {
                records = currentRrset.getJSONArray("records");
                if (records == null) records = new JSONArray();
            }
            
            JSONArray newRecords = new JSONArray();
            boolean foundOld = false;
            for (int i = 0; i < records.size(); i++) {
                JSONObject rec = records.getJSONObject(i);
                String recContent = rec.getStr("content");
                boolean match;
                if ("TXT".equalsIgnoreCase(type)) {
                    String oldQuoted = oldValue != null && oldValue.startsWith("\"") ? oldValue : quoteTxt(oldValue);
                    match = oldQuoted.equals(recContent) || oldValue.equals(unquoteTxtIfNeeded(recContent));
                } else {
                    match = oldValue.equals(recContent);
                }
                if (match) {
                    foundOld = true;
                    // replace
                    JSONObject newRec = new JSONObject();
                    newRec.set("content", newRecordContent);
                    newRec.set("disabled", rec.getBool("disabled", false));
                    newRecords.add(newRec);
                } else {
                    newRecords.add(rec);
                }
            }
            
            if (!foundOld) {
                JSONObject newRec = new JSONObject();
                newRec.set("content", newRecordContent);
                newRec.set("disabled", false);
                newRecords.add(newRec);
            }
            
            long finalTtl = ttl != null ? ttl : (currentRrset != null ? currentRrset.getLong("ttl", 600L) : 600L);
            patchRrset(accessKey, secretKey, zoneName, newFullName, type, finalTtl, newRecords);
        } else {
            // Different RRset: perform atomic cross-RRset patch (single PATCH with two rrsets)
            // 1) Build old rrset without the old value
            JSONObject oldRrset = new JSONObject();
            oldRrset.set("name", oldFullName);
            oldRrset.set("type", oldType);
            JSONObject currentOld = getRrset(accessKey, secretKey, zoneName, oldFullName, oldType);
            long oldTtl = currentOld != null ? currentOld.getLong("ttl", 600L) : 600L;
            oldRrset.set("ttl", oldTtl);
            JSONArray oldRecords = new JSONArray();
            if (currentOld != null && currentOld.getJSONArray("records") != null) {
                JSONArray recs = currentOld.getJSONArray("records");
                for (int i = 0; i < recs.size(); i++) {
                    JSONObject rec = recs.getJSONObject(i);
                    String recContent = rec.getStr("content");
                    boolean match;
                    if ("TXT".equalsIgnoreCase(oldType)) {
                        String oldQuoted = oldValue != null && oldValue.startsWith("\"") ? oldValue : quoteTxt(oldValue);
                        match = oldQuoted.equals(recContent) || oldValue.equals(unquoteTxtIfNeeded(recContent));
                    } else {
                        match = oldValue.equals(recContent);
                    }
                    if (!match) {
                        oldRecords.add(rec);
                    }
                }
            }
            if (oldRecords.isEmpty()) {
                oldRrset.set("changetype", "DELETE");
                oldRrset.set("records", new JSONArray());
            } else {
                oldRrset.set("changetype", "REPLACE");
                oldRrset.set("records", oldRecords);
            }

            // 2) Build new rrset with the new value appended (avoid duplicates)
            JSONObject newRrset = new JSONObject();
            newRrset.set("name", newFullName);
            newRrset.set("type", type);
            JSONObject currentNew = getRrset(accessKey, secretKey, zoneName, newFullName, type);
            long newTtl = ttl != null ? ttl : (currentNew != null ? currentNew.getLong("ttl", 600L) : 600L);
            newRrset.set("ttl", newTtl);
            JSONArray newRecords = new JSONArray();
            if (currentNew != null && currentNew.getJSONArray("records") != null) {
                newRecords = currentNew.getJSONArray("records");
            }
            boolean exists = false;
            for (int i = 0; i < newRecords.size(); i++) {
                if (newRecordContent.equals(newRecords.getJSONObject(i).getStr("content"))) {
                    exists = true; break;
                }
            }
            if (!exists) {
                JSONObject rec = new JSONObject();
                rec.set("content", newRecordContent);
                rec.set("disabled", false);
                newRecords.add(rec);
            }
            newRrset.set("changetype", "REPLACE");
            newRrset.set("records", newRecords);

            JSONArray rrsets = new JSONArray();
            rrsets.add(oldRrset);
            rrsets.add(newRrset);
            patchRrsets(accessKey, secretKey, zoneName, rrsets);
        }
        return newFullName + "|" + type + "|" + newRecordContent;
    }

    public void deleteDomainRecord(String accessKey, String secretKey, String domainName, String recordId) throws Exception {
        if (recordId == null || !recordId.contains("|")) return;
        String[] parts = recordId.split("\\|");
        String fullName = parts[0];
        String type = parts[1];
        String value = parts.length > 2 ? parts[2] : "";
        
        String zoneName = domainName + ".";
        
        JSONObject currentRrset = getRrset(accessKey, secretKey, zoneName, fullName, type);
        if (currentRrset == null) return;
        
        JSONArray records = currentRrset.getJSONArray("records");
        if (records == null || records.isEmpty()) return;
        
        JSONArray newRecords = new JSONArray();
        for (int i = 0; i < records.size(); i++) {
            JSONObject rec = records.getJSONObject(i);
            String recContent = rec.getStr("content");
            if (!isRecordContentMatch(type, value, recContent)) {
                newRecords.add(rec);
            }
        }
        
        long ttl = currentRrset.getLong("ttl", 600L);
        patchRrset(accessKey, secretKey, zoneName, fullName, type, ttl, newRecords);
    }
    
    public int countRecordsByPrefix(String accessKey, String secretKey, String domainName, String rr, String type) throws Exception {
        String zoneName = domainName + ".";
        String fullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;
        JSONObject rrset = getRrset(accessKey, secretKey, zoneName, fullName, type);
        if (rrset == null) return 0;
        JSONArray records = rrset.getJSONArray("records");
        return records == null ? 0 : records.size();
    }

    public void setDomainRecordStatus(String accessKey, String secretKey, String domainName, String recordId, boolean enable) throws Exception {
        if (recordId == null || !recordId.contains("|")) return;
        String[] parts = recordId.split("\\|", 3);
        String fullName = parts[0];
        String type = parts[1];
        String value = parts.length > 2 ? parts[2] : "";
        
        String zoneName = domainName + ".";
        
        JSONObject currentRrset = getRrset(accessKey, secretKey, zoneName, fullName, type);
        if (currentRrset == null) return;
        
        JSONArray records = currentRrset.getJSONArray("records");
        if (records == null || records.isEmpty()) return;
        
        for (int i = 0; i < records.size(); i++) {
            JSONObject rec = records.getJSONObject(i);
            String recContent = rec.getStr("content");
            boolean match = isRecordContentMatch(type, value, recContent);
            if (match) {
                rec.set("disabled", !enable);
            }
        }
        
        long ttl = currentRrset.getLong("ttl", 600L);
        patchRrset(accessKey, secretKey, zoneName, fullName, type, ttl, records);
    }

    /**
     * 添加 PowerDNS LUA 记录集（整组 REPLACE）
     */
    public String addDomainRecordSet(String accessKey, String secretKey, String domainName, String rr,
                                     String logicalType, List<String> values, String loadBalance, Long ttl,
                                     boolean healthCheckEnabled, Integer healthCheckPort) throws Exception {
        String zoneName = domainName + ".";
        String fullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;
        String luaContent = PowerDnsLuaUtil.buildLuaContent(
                logicalType, values, loadBalance, healthCheckEnabled, healthCheckPort);

        JSONObject existing = getRrset(accessKey, secretKey, zoneName, fullName, "LUA");
        long finalTtl = existing != null ? Math.min(existing.getLong("ttl", ttl), ttl) : ttl;

        JSONArray records = new JSONArray();
        JSONObject rec = new JSONObject();
        rec.set("content", luaContent);
        rec.set("disabled", false);
        records.add(rec);

        mergePatchLuaRrset(accessKey, secretKey, zoneName, fullName, finalTtl,
                java.util.Set.of(logicalType.toUpperCase()), records, LuaReplaceScope.NON_EALIAS);
        return fullName + "|LUA|" + luaContent;
    }

    /**
     * 更新 PowerDNS LUA 记录集
     */
    public String updateDomainRecordSet(String accessKey, String secretKey, String domainName, String recordId, String rr,
                                        String logicalType, List<String> values, String loadBalance, Long ttl,
                                        boolean healthCheckEnabled, Integer healthCheckPort) throws Exception {
        String zoneName = domainName + ".";
        String fullName = "@".equals(rr) ? zoneName : rr + "." + zoneName;
        String newLuaContent = PowerDnsLuaUtil.buildLuaContent(
                logicalType, values, loadBalance, healthCheckEnabled, healthCheckPort);

        if (recordId != null && recordId.contains("|")) {
            String[] parts = recordId.split("\\|", 3);
            String oldFullName = parts[0];
            String oldType = parts[1];

            if (!oldFullName.equalsIgnoreCase(fullName)) {
                deleteDomainRecord(accessKey, secretKey, domainName, recordId);
                return addDomainRecordSet(accessKey, secretKey, domainName, rr, logicalType, values, loadBalance, ttl,
                        healthCheckEnabled, healthCheckPort);
            }

            if ("LUA".equalsIgnoreCase(oldType)) {
                JSONObject current = getRrset(accessKey, secretKey, zoneName, fullName, "LUA");
                long finalTtl = ttl != null ? ttl : (current != null ? current.getLong("ttl", 600L) : 600L);
                JSONArray records = new JSONArray();
                JSONObject rec = new JSONObject();
                rec.set("content", newLuaContent);
                rec.set("disabled", false);
                records.add(rec);
                mergePatchLuaRrset(accessKey, secretKey, zoneName, fullName, finalTtl,
                        java.util.Set.of(logicalType.toUpperCase()), records, LuaReplaceScope.NON_EALIAS);
                return fullName + "|LUA|" + newLuaContent;
            }

            // 从单记录类型迁移到 LUA 记录集：删除旧 rrset 后合并写入 LUA
            JSONObject oldRrset = getRrset(accessKey, secretKey, zoneName, oldFullName, oldType);
            JSONArray rrsets = new JSONArray();
            if (oldRrset != null) {
                JSONObject deleteOld = new JSONObject();
                deleteOld.set("name", oldFullName);
                deleteOld.set("type", oldType);
                deleteOld.set("ttl", oldRrset.getLong("ttl", 600L));
                deleteOld.set("changetype", "DELETE");
                deleteOld.set("records", new JSONArray());
                rrsets.add(deleteOld);
            }
            long finalTtl = ttl != null ? ttl : 600L;
            JSONArray newRecords = new JSONArray();
            JSONObject rec = new JSONObject();
            rec.set("content", newLuaContent);
            rec.set("disabled", false);
            newRecords.add(rec);
            JSONArray mergedLua = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, finalTtl,
                    java.util.Set.of(logicalType.toUpperCase()), newRecords, LuaReplaceScope.NON_EALIAS);
            appendLuaRrsetChange(rrsets, fullName, finalTtl, mergedLua);
            patchRrsets(accessKey, secretKey, zoneName, rrsets);
            return fullName + "|LUA|" + newLuaContent;
        }

        return addDomainRecordSet(accessKey, secretKey, domainName, rr, logicalType, values, loadBalance, ttl,
                healthCheckEnabled, healthCheckPort);
    }

    /**
     * 删除 PowerDNS LUA 记录集（删除整个 LUA rrset）
     */
    public void deleteDomainRecordSet(String accessKey, String secretKey, String domainName, String recordId) throws Exception {
        if (recordId == null || !recordId.contains("|")) return;
        String[] parts = recordId.split("\\|", 3);
        String fullName = parts[0];
        String zoneName = domainName + ".";
        String logicalType;
        if (PowerDnsGeoLineUtil.isGeoUpstreamId(recordId)) {
            logicalType = PowerDnsGeoLineUtil.extractLogicalTypeFromGeoUpstreamId(recordId);
        } else {
            String luaContent = parts.length > 2 ? parts[2] : "";
            logicalType = PowerDnsLuaUtil.extractLogicalTypeFromLuaContent(luaContent);
        }
        if (logicalType.isBlank()) {
            log.warn("无法从 upstreamId 解析 LUA 逻辑类型，跳过删除以免误删同主机其他 LUA: {}", recordId);
            return;
        }
        mergePatchLuaRrset(accessKey, secretKey, zoneName, fullName, 600L,
                java.util.Set.of(logicalType), new JSONArray(), LuaReplaceScope.NON_EALIAS);
    }

    private enum LuaReplaceScope {
        EALIAS,
        NON_EALIAS
    }

    /**
     * 创建或更新 E-ALIAS 对应的 PowerDNS LUA 记录（A/AAAA 双栈）。
     * 与同一主机名下的其他 LUA 记录（如地理分流 TXT）合并共存。
     */
    public String replaceEAliasLuaRecords(String accessKey, String secretKey, String domainName, String rr,
                                          List<String> ipv4s, List<String> ipv6s, Long ttl, boolean enabled) throws Exception {
        String zoneName = domainName + ".";
        String fullName = buildFullName(domainName, rr);
        JSONArray records = buildEAliasLuaRecords(ipv4s, ipv6s, enabled);
        if (records.isEmpty()) {
            throw new IllegalArgumentException("E-ALIAS LUA 记录内容不能为空");
        }

        java.util.Set<String> affectedTypes = new java.util.HashSet<>();
        if (ipv4s != null && !ipv4s.isEmpty()) {
            affectedTypes.add("A");
        }
        if (ipv6s != null && !ipv6s.isEmpty()) {
            affectedTypes.add("AAAA");
        }
        mergePatchLuaRrset(accessKey, secretKey, zoneName, fullName, ttl, affectedTypes, records, LuaReplaceScope.EALIAS);
        return fullName + "|LUA|E-ALIAS";
    }

    public void deleteEAliasRecord(String accessKey, String secretKey, String domainName, String recordId) throws Exception {
        if (recordId == null || !recordId.contains("|")) {
            return;
        }
        String fullName = recordId.split("\\|", 2)[0];
        String zoneName = domainName + ".";
        mergePatchLuaRrset(accessKey, secretKey, zoneName, fullName, 600L,
                java.util.Set.of("A", "AAAA"), new JSONArray(), LuaReplaceScope.EALIAS);
    }

    public void setEAliasRecordStatus(String accessKey, String secretKey, String domainName, String recordId, boolean enable) throws Exception {
        if (recordId == null || !recordId.contains("|")) {
            return;
        }
        String fullName = recordId.split("\\|", 2)[0];
        String zoneName = domainName + ".";
        JSONObject currentRrset = getRrset(accessKey, secretKey, zoneName, fullName, "LUA");
        if (currentRrset == null) {
            return;
        }
        JSONArray records = currentRrset.getJSONArray("records");
        if (records == null || records.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < records.size(); i++) {
            JSONObject rec = records.getJSONObject(i);
            String content = rec.getStr("content");
            if (PowerDnsLuaUtil.isEAliasLuaContent(content)) {
                rec.set("disabled", !enable);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        long ttl = currentRrset.getLong("ttl", 600L);
        patchRrset(accessKey, secretKey, zoneName, fullName, "LUA", ttl, records);
    }

    private JSONArray buildEAliasLuaRecords(List<String> ipv4s, List<String> ipv6s, boolean enabled) {
        JSONArray records = new JSONArray();
        if (ipv4s != null && !ipv4s.isEmpty()) {
            JSONObject rec = new JSONObject();
            rec.set("content", PowerDnsLuaUtil.buildEAliasLuaContent("A", ipv4s));
            rec.set("disabled", !enabled);
            records.add(rec);
        }
        if (ipv6s != null && !ipv6s.isEmpty()) {
            JSONObject rec = new JSONObject();
            rec.set("content", PowerDnsLuaUtil.buildEAliasLuaContent("AAAA", ipv6s));
            rec.set("disabled", !enabled);
            records.add(rec);
        }
        return records;
    }

    public String buildFullName(String domainName, String rr) {
        String zoneName = domainName + ".";
        return "@".equals(rr) ? zoneName : rr + "." + zoneName;
    }

    public String formatRecordContent(String type, String value, Integer priority) {
        return formatPowerDnsContent(type, value, priority);
    }

    public String buildPlainUpstreamId(String domainName, String rr, String type, String content) {
        return buildFullName(domainName, rr) + "|" + type + "|" + content;
    }

    public String buildLuaUpstreamId(String domainName, String rr, String luaContent) {
        return buildFullName(domainName, rr) + "|LUA|" + luaContent;
    }

    /**
     * 清理同主机+类型的普通记录，并移除该类型对应的非 E-ALIAS LUA 条目（保留 E-ALIAS 等其他 LUA）。
     */
    public void cleanupHostTypeRrsets(String accessKey, String secretKey, String domainName,
                                      String rr, String recordType) throws Exception {
        cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, recordType, PowerDnsLuaUtil.LuaPreservationContext.empty());
    }

    public void cleanupHostTypeRrsets(String accessKey, String secretKey, String domainName,
                                      String rr, String recordType,
                                      PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        String zoneName = domainName + ".";
        String fullName = buildFullName(domainName, rr);
        JSONArray rrsets = new JSONArray();

        JSONObject deleteNative = new JSONObject();
        deleteNative.set("name", fullName);
        deleteNative.set("type", recordType.toUpperCase());
        deleteNative.set("ttl", 600L);
        deleteNative.set("changetype", "DELETE");
        deleteNative.set("records", new JSONArray());
        rrsets.add(deleteNative);

        JSONArray mergedLua = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, 600L,
                java.util.Set.of(recordType.toUpperCase()), new JSONArray(), LuaReplaceScope.NON_EALIAS,
                preservationContext);
        appendLuaRrsetChange(rrsets, fullName, 600L, mergedLua);

        patchRrsets(accessKey, secretKey, zoneName, rrsets);
    }

    public void replacePlainRecord(String accessKey, String secretKey, String domainName, String rr,
                                   String recordType, String content, long ttl) throws Exception {
        replacePlainRecord(accessKey, secretKey, domainName, rr, recordType, content, ttl,
                PowerDnsLuaUtil.LuaPreservationContext.empty());
    }

    public void replacePlainRecord(String accessKey, String secretKey, String domainName, String rr,
                                   String recordType, String content, long ttl,
                                   PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        replacePlainRecords(accessKey, secretKey, domainName, rr, recordType, List.of(content), ttl, preservationContext);
    }

    /**
     * 以普通 RRset（非 LUA）整组 REPLACE 同主机+类型记录，并清理该逻辑类型对应的托管 LUA。
     * 用于 NS 等多值原生记录：上游写入多条单值 records，而非 LUA 记录集。
     */
    public void replacePlainRecords(String accessKey, String secretKey, String domainName, String rr,
                                    String recordType, List<String> contents, long ttl,
                                    PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        if (contents == null || contents.isEmpty()) {
            cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, recordType, preservationContext);
            return;
        }
        String zoneName = domainName + ".";
        String fullName = buildFullName(domainName, rr);
        JSONArray rrsets = new JSONArray();

        JSONArray mergedLua = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, ttl,
                java.util.Set.of(recordType.toUpperCase()), new JSONArray(), LuaReplaceScope.NON_EALIAS,
                preservationContext);
        appendLuaRrsetChange(rrsets, fullName, ttl, mergedLua);

        JSONArray records = new JSONArray();
        java.util.LinkedHashSet<String> uniqueContents = new java.util.LinkedHashSet<>();
        for (String content : contents) {
            if (content == null || content.isBlank()) {
                continue;
            }
            uniqueContents.add(content);
        }
        if (uniqueContents.isEmpty()) {
            cleanupHostTypeRrsets(accessKey, secretKey, domainName, rr, recordType, preservationContext);
            return;
        }
        for (String content : uniqueContents) {
            JSONObject rec = new JSONObject();
            rec.set("content", content);
            rec.set("disabled", false);
            records.add(rec);
        }

        JSONObject nativeRrset = new JSONObject();
        nativeRrset.set("name", fullName);
        nativeRrset.set("type", recordType.toUpperCase());
        nativeRrset.set("ttl", ttl);
        nativeRrset.set("changetype", "REPLACE");
        nativeRrset.set("records", records);
        rrsets.add(nativeRrset);

        patchRrsets(accessKey, secretKey, zoneName, rrsets);
    }

    public void replaceLuaRecord(String accessKey, String secretKey, String domainName, String rr,
                                 String luaContent, long ttl) throws Exception {
        replaceLuaRecord(accessKey, secretKey, domainName, rr, luaContent, ttl,
                PowerDnsLuaUtil.LuaPreservationContext.empty());
    }

    public void replaceLuaRecord(String accessKey, String secretKey, String domainName, String rr,
                                 String luaContent, long ttl,
                                 PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        String zoneName = domainName + ".";
        String fullName = buildFullName(domainName, rr);
        String logicalType = PowerDnsLuaUtil.extractLogicalTypeFromLuaContent(luaContent);

        JSONArray rrsets = new JSONArray();
        JSONObject existingNative = getRrset(accessKey, secretKey, zoneName, fullName, logicalType);
        if (existingNative != null) {
            JSONObject deleteNative = new JSONObject();
            deleteNative.set("name", fullName);
            deleteNative.set("type", existingNative.getStr("type"));
            deleteNative.set("ttl", existingNative.getLong("ttl", ttl));
            deleteNative.set("changetype", "DELETE");
            deleteNative.set("records", new JSONArray());
            rrsets.add(deleteNative);
        }

        JSONArray newEntries = new JSONArray();
        JSONObject rec = new JSONObject();
        rec.set("content", luaContent);
        rec.set("disabled", false);
        newEntries.add(rec);

        JSONArray mergedLua = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, ttl,
                java.util.Set.of(logicalType), newEntries, LuaReplaceScope.NON_EALIAS, preservationContext);
        appendLuaRrsetChange(rrsets, fullName, ttl, mergedLua);

        patchRrsets(accessKey, secretKey, zoneName, rrsets);
    }

    public void replaceGeoLuaRecord(String accessKey, String secretKey, String domainName, String rr,
                                    String recordType, String luaContent, long ttl) throws Exception {
        replaceGeoLuaRecord(accessKey, secretKey, domainName, rr, recordType, luaContent, ttl,
                PowerDnsLuaUtil.LuaPreservationContext.empty());
    }

    public void replaceGeoLuaRecord(String accessKey, String secretKey, String domainName, String rr,
                                    String recordType, String luaContent, long ttl,
                                    PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        String zoneName = domainName + ".";
        String fullName = buildFullName(domainName, rr);
        JSONArray rrsets = new JSONArray();

        JSONObject deleteNative = new JSONObject();
        deleteNative.set("name", fullName);
        deleteNative.set("type", recordType.toUpperCase());
        deleteNative.set("ttl", ttl);
        deleteNative.set("changetype", "DELETE");
        deleteNative.set("records", new JSONArray());
        rrsets.add(deleteNative);

        JSONArray newEntries = new JSONArray();
        JSONObject rec = new JSONObject();
        rec.set("content", luaContent);
        rec.set("disabled", false);
        newEntries.add(rec);

        JSONArray mergedLua = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, ttl,
                java.util.Set.of(recordType.toUpperCase()), newEntries, LuaReplaceScope.NON_EALIAS,
                preservationContext);
        appendLuaRrsetChange(rrsets, fullName, ttl, mergedLua);

        patchRrsets(accessKey, secretKey, zoneName, rrsets);
    }

    private void mergePatchLuaRrset(String accessKey, String secretKey, String zoneName, String fullName, long ttl,
                                    java.util.Set<String> affectedTypes, JSONArray newEntries,
                                    LuaReplaceScope scope) throws Exception {
        JSONArray merged = buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, ttl,
                affectedTypes, newEntries, scope, PowerDnsLuaUtil.LuaPreservationContext.empty());
        patchLuaRrset(accessKey, secretKey, zoneName, fullName, ttl, merged);
    }

    private JSONArray buildMergedLuaRecords(String accessKey, String secretKey, String zoneName, String fullName,
                                            long ttl, java.util.Set<String> affectedTypes, JSONArray newEntries,
                                            LuaReplaceScope scope) throws Exception {
        return buildMergedLuaRecords(accessKey, secretKey, zoneName, fullName, ttl,
                affectedTypes, newEntries, scope, PowerDnsLuaUtil.LuaPreservationContext.empty());
    }

    private JSONArray buildMergedLuaRecords(String accessKey, String secretKey, String zoneName, String fullName,
                                            long ttl, java.util.Set<String> affectedTypes, JSONArray newEntries,
                                            LuaReplaceScope scope,
                                            PowerDnsLuaUtil.LuaPreservationContext preservationContext) throws Exception {
        PowerDnsLuaUtil.LuaPreservationContext context = preservationContext == null
                ? PowerDnsLuaUtil.LuaPreservationContext.empty()
                : preservationContext;
        JSONObject existing = getRrset(accessKey, secretKey, zoneName, fullName, "LUA");
        JSONArray merged = new JSONArray();
        if (existing != null && existing.getJSONArray("records") != null) {
            JSONArray existingRecords = existing.getJSONArray("records");
            for (int i = 0; i < existingRecords.size(); i++) {
                JSONObject rec = existingRecords.getJSONObject(i);
                String content = rec.getStr("content");
                String logicalType = PowerDnsLuaUtil.extractLogicalTypeFromLuaContent(content);
                boolean affected = affectedTypes.contains(logicalType);
                boolean shouldRemove = switch (scope) {
                    case EALIAS -> affected && PowerDnsLuaUtil.isEAliasLuaContent(content);
                    case NON_EALIAS -> affected
                            && PowerDnsLuaUtil.isManagedNonEaliasLuaContent(content)
                            && !context.shouldPreserve(content, logicalType);
                };
                if (!shouldRemove) {
                    merged.add(rec);
                }
            }
        }
        if (newEntries != null) {
            for (int i = 0; i < newEntries.size(); i++) {
                merged.add(newEntries.getJSONObject(i));
            }
        }
        return dedupeLuaRecordsByContent(merged);
    }

    private JSONArray dedupeLuaRecordsByContent(JSONArray records) {
        if (records == null || records.isEmpty()) {
            return records == null ? new JSONArray() : records;
        }
        JSONArray deduped = new JSONArray();
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (int i = 0; i < records.size(); i++) {
            JSONObject rec = records.getJSONObject(i);
            String content = rec.getStr("content");
            if (content != null && seen.add(content)) {
                deduped.add(rec);
            }
        }
        return deduped;
    }

    private void appendLuaRrsetChange(JSONArray rrsets, String fullName, long ttl, JSONArray mergedRecords) {
        JSONObject luaRrset = new JSONObject();
        luaRrset.set("name", fullName);
        luaRrset.set("type", "LUA");
        luaRrset.set("ttl", ttl);
        if (mergedRecords == null || mergedRecords.isEmpty()) {
            luaRrset.set("changetype", "DELETE");
            luaRrset.set("records", new JSONArray());
        } else {
            luaRrset.set("changetype", "REPLACE");
            luaRrset.set("records", mergedRecords);
        }
        rrsets.add(luaRrset);
    }

    private void patchLuaRrset(String accessKey, String secretKey, String zoneName, String fullName,
                               long ttl, JSONArray mergedRecords) throws Exception {
        JSONObject existing = getRrset(accessKey, secretKey, zoneName, fullName, "LUA");
        long finalTtl = existing != null ? Math.min(existing.getLong("ttl", ttl), ttl) : ttl;
        if (mergedRecords == null || mergedRecords.isEmpty()) {
            if (existing != null) {
                patchRrset(accessKey, secretKey, zoneName, fullName, "LUA", finalTtl, new JSONArray());
            }
            return;
        }
        patchRrset(accessKey, secretKey, zoneName, fullName, "LUA", finalTtl, mergedRecords);
    }

    private boolean isRecordContentMatch(String type, String value, String recContent) {
        if ("TXT".equalsIgnoreCase(type)) {
            String quoted = value != null && value.startsWith("\"") ? value : quoteTxt(value);
            return quoted.equals(recContent) || value.equals(unquoteTxtIfNeeded(recContent));
        }
        if ("LUA".equalsIgnoreCase(type)) {
            return value != null && value.equals(recContent);
        }
        if (isDomainLikeRecordType(type)) {
            return normalizeDomainRecordContent(value).equals(normalizeDomainRecordContent(recContent));
        }
        return value != null && value.equals(recContent);
    }

    private boolean isDomainLikeRecordType(String type) {
        if (type == null) {
            return false;
        }
        return switch (type.toUpperCase()) {
            case "CNAME", "NS", "DNAME", "PTR", "ALIAS" -> true;
            default -> false;
        };
    }

    private String normalizeDomainRecordContent(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim();
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.toLowerCase(java.util.Locale.ROOT);
    }

    private JSONObject getRrset(String accessKey, String secretKey, String zoneName, String fullName, String type) throws Exception {
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones/" + zoneName, accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                return null;
            }
            JSONObject zone = JSONUtil.parseObj(response.body());
            JSONArray rrsets = zone.getJSONArray("rrsets");
            if (rrsets == null) return null;
            for (int i = 0; i < rrsets.size(); i++) {
                JSONObject rrset = rrsets.getJSONObject(i);
                if (type.equalsIgnoreCase(rrset.getStr("type")) && fullName.equalsIgnoreCase(rrset.getStr("name"))) {
                    return rrset;
                }
            }
        }
        return null;
    }

    private void patchRrset(String accessKey, String secretKey, String zoneName, String fullName, String type, long ttl, JSONArray records) throws Exception {
        JSONObject rrset = new JSONObject();
        rrset.set("name", fullName);
        rrset.set("type", type);
        rrset.set("ttl", ttl);
        rrset.set("changetype", (records == null || records.isEmpty()) ? "DELETE" : "REPLACE");
        rrset.set("records", records == null ? new JSONArray() : records);

        JSONArray rrsets = new JSONArray();
        rrsets.add(rrset);
        patchRrsets(accessKey, secretKey, zoneName, rrsets);
    }

    private void patchRrsets(String accessKey, String secretKey, String zoneName, JSONArray rrsets) throws Exception {
        JSONObject body = new JSONObject();
        body.set("rrsets", rrsets);

        String baseUrl = accessKey;
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String url = baseUrl + "/api/v1/servers/localhost/zones/" + zoneName;

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("X-API-Key", secretKey)
                .header("Content-Type", "application/json")
                .method("PATCH", java.net.http.HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new BusinessException("PowerDNS patch record failed: " + status + " " + response.body());
        }
    }

    private String formatPowerDnsContent(String type, String value, Integer priority) {
        if (type == null || value == null) {
            return value;
        }
        String normalized = value.trim();
        switch (type.toUpperCase()) {
            case "TXT":
                return quoteTxt(normalized);
            case "MX": {
                String host = ensureTrailingDot(normalized);
                return priority != null ? priority + " " + host : host;
            }
            case "CNAME":
            case "NS":
            case "DNAME":
            case "PTR":
            case "ALIAS":
                return ensureTrailingDot(normalized);
            case "SRV": {
                String[] tokens = normalized.split("\\s+");
                if (tokens.length == 4) {
                    tokens[3] = ensureTrailingDot(tokens[3]);
                    return String.join(" ", tokens);
                }
                return normalized;
            }
            case "AFSDB": {
                String[] parts = normalized.split("\\s+", 2);
                if (parts.length == 2) {
                    return parts[0] + " " + ensureTrailingDot(parts[1]);
                }
                return normalized;
            }
            case "RP": {
                String[] parts = normalized.split("\\s+", 2);
                if (parts.length == 2) {
                    return ensureTrailingDot(parts[0]) + " " + ensureTrailingDot(parts[1]);
                }
                return normalized;
            }
            case "NAPTR":
                return formatNaptrContent(normalized);
            default:
                return normalized;
        }
    }

    private String formatNaptrContent(String value) {
        String[] head = value.split("\\s+", 3);
        if (head.length < 3) {
            return value;
        }
        String order = head[0];
        String preference = head[1];
        String rest = head[2];
        java.util.List<String> fields = splitQuotedFields(rest);
        if (fields.isEmpty()) {
            return value;
        }
        String replacement = fields.get(fields.size() - 1);
        if (!".".equals(replacement) && !replacement.endsWith(".")) {
            fields.set(fields.size() - 1, replacement + ".");
        }
        return order + " " + preference + " " + String.join(" ", fields);
    }

    private java.util.List<String> splitQuotedFields(String rest) {
        java.util.List<String> fields = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
                continue;
            }
            if (!inQuotes && Character.isWhitespace(c)) {
                if (!current.isEmpty()) {
                    fields.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty()) {
            fields.add(current.toString());
        }
        return fields;
    }

    private String ensureTrailingDot(String value) {
        if (value == null || value.isBlank() || ".".equals(value.trim())) {
            return value == null ? "" : value.trim();
        }
        String trimmed = value.trim();
        return trimmed.endsWith(".") ? trimmed : trimmed + ".";
    }

    private String quoteTxt(String v) {
        if (v == null) return "\"\"";
        // If already quoted, pass-through (hutool JSON will escape accordingly)
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            return v;
        }
        String escaped = v.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + escaped + "\"";
    }

    private String unquoteTxtIfNeeded(String s) {
        if (s == null) return null;
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            String inner = s.substring(1, s.length() - 1);
            return inner.replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return s;
    }

    /**
     * 启用或暂停 zone apex 的 SOA 与 NS 记录（不删除记录）
     */
    public void setZoneSoaAndRootNsEnabled(String accessKey, String secretKey, String domainName, boolean enabled) throws Exception {
        String zoneName = domainName + ".";
        for (String type : List.of("SOA", "NS")) {
            JSONObject rrset = getRrset(accessKey, secretKey, zoneName, zoneName, type);
            if (rrset == null) {
                continue;
            }
            JSONArray records = rrset.getJSONArray("records");
            if (records == null || records.isEmpty()) {
                continue;
            }
            JSONArray updated = new JSONArray();
            for (int i = 0; i < records.size(); i++) {
                JSONObject rec = records.getJSONObject(i);
                JSONObject newRec = new JSONObject(rec);
                newRec.set("disabled", !enabled);
                updated.add(newRec);
            }
            long ttl = rrset.getLong("ttl", 3600L);
            patchRrset(accessKey, secretKey, zoneName, zoneName, type, ttl, updated);
        }
    }

    /**
     * 确保 zone 存在且 apex SOA 与 NS 记录齐全
     */
    public void ensureZoneSoaAndNs(String accessKey, String secretKey, String domainName,
                                   List<String> nsServers, String adminEmail,
                                   int soaTtl, int refresh, int retry, int expire, int minimum) throws Exception {
        addDomain(accessKey, secretKey, domainName);
        String zoneName = domainName + ".";
        String mname = nsServers.isEmpty() ? "ns1." + zoneName : ensureTrailingDot(nsServers.get(0));
        String rname;
        if (adminEmail != null && adminEmail.contains("@")) {
            rname = ensureTrailingDot(adminEmail.replace("@", "."));
        } else {
            rname = ensureTrailingDot("hostmaster." + domainName);
        }
        String soaContent = mname + " " + ensureTrailingDot(rname) + " " + System.currentTimeMillis() / 1000
                + " " + refresh + " " + retry + " " + expire + " " + minimum;

        JSONArray soaRecords = new JSONArray();
        JSONObject soaRec = new JSONObject();
        soaRec.set("content", soaContent);
        soaRec.set("disabled", false);
        soaRecords.add(soaRec);
        patchRrset(accessKey, secretKey, zoneName, zoneName, "SOA", soaTtl, soaRecords);

        JSONArray nsRecords = new JSONArray();
        for (String ns : nsServers) {
            JSONObject nsRec = new JSONObject();
            nsRec.set("content", ensureTrailingDot(ns));
            nsRec.set("disabled", false);
            nsRecords.add(nsRec);
        }
        if (!nsRecords.isEmpty()) {
            patchRrset(accessKey, secretKey, zoneName, zoneName, "NS", soaTtl, nsRecords);
        }
    }

    /**
     * 删除 zone apex 的 SOA 与 NS 记录（不删除 zone 及其他记录）
     */
    public void deleteZoneSoaAndRootNs(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        patchRrset(accessKey, secretKey, zoneName, zoneName, "SOA", 3600L, new JSONArray());
        patchRrset(accessKey, secretKey, zoneName, zoneName, "NS", 3600L, new JSONArray());
    }

    public boolean hasSoaAndNsRecords(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        JSONObject soa = getRrset(accessKey, secretKey, zoneName, zoneName, "SOA");
        JSONObject ns = getRrset(accessKey, secretKey, zoneName, zoneName, "NS");
        boolean hasSoa = soa != null && soa.getJSONArray("records") != null && !soa.getJSONArray("records").isEmpty();
        boolean hasNs = ns != null && ns.getJSONArray("records") != null && !ns.getJSONArray("records").isEmpty();
        return hasSoa && hasNs;
    }

    public void deleteZone(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        try (HttpResponse response = createDeleteRequest("/api/v1/servers/localhost/zones/" + zoneName, accessKey, secretKey).execute()) {
            if (response.getStatus() != 204 && response.getStatus() != 200 && response.getStatus() != 404) {
                throw new BusinessException("PowerDNS delete zone failed: " + response.getStatus());
            }
        }
    }

    public JSONObject getZone(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones/" + zoneName + "?dnssec=true", accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                throw new BusinessException("PowerDNS get zone failed: " + response.getStatus() + " " + response.body());
            }
            return JSONUtil.parseObj(response.body());
        }
    }

    public void setZoneDnssecEnabled(String accessKey, String secretKey, String domainName, boolean enabled) throws Exception {
        String zoneName = domainName + ".";
        JSONObject body = new JSONObject();
        body.set("dnssec", enabled);
        putZone(accessKey, secretKey, zoneName, body);
    }

    public boolean isZoneDnssecEnabled(String accessKey, String secretKey, String domainName) throws Exception {
        JSONObject zone = getZone(accessKey, secretKey, domainName);
        return zone.getBool("dnssec", false);
    }

    public List<String> getZoneDelegationDsRecords(String accessKey, String secretKey, String domainName) throws Exception {
        String zoneName = domainName + ".";
        try (HttpResponse response = createRequest("/api/v1/servers/localhost/zones/" + zoneName + "/cryptokeys", accessKey, secretKey).execute()) {
            if (!response.isOk()) {
                throw new BusinessException("PowerDNS list cryptokeys failed: " + response.getStatus() + " " + response.body());
            }
            JSONArray keys = JSONUtil.parseArray(response.body());
            List<String> dsRecords = new ArrayList<>();
            java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
            for (int i = 0; i < keys.size(); i++) {
                JSONObject key = keys.getJSONObject(i);
                JSONArray dsArray = key.getJSONArray("ds");
                if (dsArray == null) {
                    continue;
                }
                for (int j = 0; j < dsArray.size(); j++) {
                    String ds = dsArray.getStr(j);
                    if (ds != null && !ds.isBlank() && seen.add(ds.trim())) {
                        dsRecords.add(ds.trim());
                    }
                }
            }
            return dsRecords;
        }
    }

    private void putZone(String accessKey, String secretKey, String zoneName, JSONObject body) throws Exception {
        String baseUrl = accessKey;
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String url = baseUrl + "/api/v1/servers/localhost/zones/" + zoneName;
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("X-API-Key", secretKey)
                .header("Content-Type", "application/json")
                .PUT(java.net.http.HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        java.net.http.HttpResponse<String> response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new BusinessException("PowerDNS update zone failed: " + status + " " + response.body());
        }
    }
}
