package com.dnsneko.backend.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dnsneko.backend.exception.BusinessException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;

@Slf4j
@Service
public class CertdService {

    private static final int TIMEOUT_MS = 30000;
    private static final int CERT_APPLY_TRIGGERED_CODE = 20013;

    public String buildToken(String keyId, String keySecret) {
        JSONObject content = new JSONObject();
        content.set("keyId", keyId);
        content.set("t", System.currentTimeMillis() / 1000);
        content.set("encrypt", false);
        content.set("signType", "md5");
        String contentStr = content.toString();
        String sign = DigestUtil.md5Hex(contentStr + keySecret);
        return Base64.encode(contentStr) + "." + Base64.encode(sign);
    }

    public CnameRecordResult addCnameRecord(String apiUrl, String keyId, String keySecret, String domain) {
        String normalizedDomain = domain.trim().toLowerCase(Locale.ROOT);
        JSONObject body = new JSONObject();
        body.set("domain", normalizedDomain);
        JSONObject response = postJson(apiUrl, keyId, keySecret, "/api/cname/record/add", body);
        assertApiSuccess(response, "添加 CNAME 记录");
        CnameRecordResult result = parseCnameRecordResult(response, normalizedDomain);
        if (result.getId() == null || !StringUtils.hasText(result.getRecordValue()) || !StringUtils.hasText(result.getHostRecord())) {
            log.warn("Certd add CNAME 响应字段不完整，尝试 getByDomain 回查: {}", trim(response.toString()));
            CnameRecordResult fetched = getCnameRecordByDomain(apiUrl, keyId, keySecret, normalizedDomain, false);
            mergeCnameRecord(result, fetched);
        }
        if (result.getId() == null) {
            throw new BusinessException(500, "Certd 添加 CNAME 记录失败：响应缺少记录 ID，response=" + trim(response.toString()));
        }
        if (!StringUtils.hasText(result.getHostRecord()) || !StringUtils.hasText(result.getRecordValue())) {
            throw new BusinessException(500, "Certd 添加 CNAME 记录失败：缺少 hostRecord/recordValue，response=" + trim(response.toString()));
        }
        return result;
    }

    public CnameRecordResult getCnameRecordByDomain(String apiUrl, String keyId, String keySecret, String domain,
                                                    boolean createOnNotFound) {
        String normalizedDomain = domain.trim().toLowerCase(Locale.ROOT);
        JSONObject body = new JSONObject();
        body.set("domain", normalizedDomain);
        body.set("createOnNotFound", createOnNotFound);
        JSONObject response = postJson(apiUrl, keyId, keySecret, "/api/cname/record/getByDomain", body);
        if (!isSuccessCode(response)) {
            return emptyCnameRecordResult(normalizedDomain);
        }
        return parseCnameRecordResult(response, normalizedDomain);
    }

    /**
     * 触发 Certd CNAME 验证，并以记录 status=valid 作为真正生效判定。
     */
    public boolean verifyCnameRecord(String apiUrl, String keyId, String keySecret, Long recordId, String domain) {
        if (recordId != null) {
            JSONObject body = new JSONObject();
            body.set("id", recordId);
            try {
                postJson(apiUrl, keyId, keySecret, "/api/cname/record/verify", body);
            } catch (BusinessException e) {
                log.warn("Certd CNAME verify 调用失败 domain={}, id={}, err={}", domain, recordId, e.getMessage());
            }
        }
        if (!StringUtils.hasText(domain)) {
            return false;
        }
        CnameRecordResult current = getCnameRecordByDomain(apiUrl, keyId, keySecret, domain, false);
        return current != null && "valid".equalsIgnoreCase(current.getStatus());
    }

    public CertApplyResult applyCertificate(String apiUrl, String keyId, String keySecret, String domain,
                                            String sslProvider, Long acmeAccountAccessId) {
        JSONObject body = new JSONObject();
        body.set("domains", domain.trim().toLowerCase(Locale.ROOT));
        body.set("autoApply", true);
        // 校验方式由 Certd「域名管理 / 已验证 CNAME 记录」决定，这里只补充颁发机构与 ACME 账号。
        // version=2 与 Certd 手动创建流水线一致：ZeroSSL 等 CA 走 ACME 账号，不再要求单独配置 EAB 授权。
        JSONObject autoApplyParams = new JSONObject();
        autoApplyParams.set("version", 2);
        if (StringUtils.hasText(sslProvider)) {
            autoApplyParams.set("sslProvider", sslProvider.trim());
        }
        if (acmeAccountAccessId != null) {
            autoApplyParams.set("acmeAccountAccessId", acmeAccountAccessId);
        }
        body.set("autoApplyParams", autoApplyParams);

        JSONObject response = postJson(apiUrl, keyId, keySecret, "/api/v1/cert/get", body);
        assertApiSuccess(response, "申请证书", CERT_APPLY_TRIGGERED_CODE);
        int code = response.getInt("code", -1);
        CertApplyResult result = new CertApplyResult();
        result.setCode(code);
        result.setMessage(response.getStr("message"));
        if (code == 0) {
            result.setSuccess(true);
            JSONObject data = extractDataObject(response);
            if (data != null) {
                JSONObject detail = data.getJSONObject("detail");
                if (detail != null) {
                    result.setCertId(readLong(detail, "id"));
                }
            }
            return result;
        }
        if (code == CERT_APPLY_TRIGGERED_CODE) {
            result.setSuccess(true);
            result.setTriggered(true);
            Object data = response.get("data");
            if (data instanceof JSONObject dataObj) {
                result.setCertId(readLong(dataObj, "certId"));
            }
            return result;
        }
        result.setSuccess(false);
        return result;
    }

    private JSONObject postJson(String apiUrl, String keyId, String keySecret, String path, JSONObject body) {
        if (!StringUtils.hasText(apiUrl)) {
            throw new BusinessException(400, "请先配置 Certd API 地址");
        }
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(keySecret)) {
            throw new BusinessException(400, "请先配置 Certd keyId 与 keySecret");
        }
        String baseUrl = apiUrl.trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String token = buildToken(keyId.trim(), keySecret.trim());
        HttpRequest request = HttpRequest.post(baseUrl + path)
                .header("x-certd-token", token)
                .header("Content-Type", "application/json")
                .body(body.toString())
                .timeout(TIMEOUT_MS);
        try (HttpResponse response = request.execute()) {
            String responseBody = response.body();
            if (!response.isOk()) {
                throw new BusinessException(500, "Certd 请求失败(" + response.getStatus() + "): " + trim(responseBody));
            }
            if (!StringUtils.hasText(responseBody)) {
                throw new BusinessException(500, "Certd 响应为空");
            }
            if (!JSONUtil.isTypeJSON(responseBody)) {
                throw new BusinessException(500, "Certd 响应格式错误: " + trim(responseBody));
            }
            return JSONUtil.parseObj(responseBody);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Certd 请求异常 path={}: {}", path, e.getMessage(), e);
            throw new BusinessException(500, "Certd 请求异常: " + e.getMessage());
        }
    }

    private boolean isSuccessCode(JSONObject response) {
        return response != null && response.getInt("code", -1) == 0;
    }

    private void assertApiSuccess(JSONObject response, String action, int... allowedCodes) {
        if (response == null) {
            throw new BusinessException(500, "Certd " + action + "失败：响应为空");
        }
        int code = response.getInt("code", -1);
        if (code == 0) {
            return;
        }
        for (int allowedCode : allowedCodes) {
            if (code == allowedCode) {
                return;
            }
        }
        String message = response.getStr("message");
        throw new BusinessException(500, "Certd " + action + "失败(code=" + code + "): "
                + (StringUtils.hasText(message) ? message : trim(response.toString())));
    }

    private void mergeCnameRecord(CnameRecordResult target, CnameRecordResult source) {
        if (source == null) {
            return;
        }
        if (target.getId() == null) {
            target.setId(source.getId());
        }
        if (!StringUtils.hasText(target.getDomain())) {
            target.setDomain(source.getDomain());
        }
        if (!StringUtils.hasText(target.getStatus())) {
            target.setStatus(source.getStatus());
        }
        if (!StringUtils.hasText(target.getHostRecord())) {
            target.setHostRecord(source.getHostRecord());
        }
        if (!StringUtils.hasText(target.getRecordValue())) {
            target.setRecordValue(source.getRecordValue());
        }
        if (!StringUtils.hasText(target.getMainDomain())) {
            target.setMainDomain(source.getMainDomain());
        }
    }

    private CnameRecordResult parseCnameRecordResult(JSONObject response, String defaultDomain) {
        JSONObject payload = extractRecordPayload(response);
        CnameRecordResult result = new CnameRecordResult();
        if (payload == null) {
            result.setDomain(defaultDomain);
            return result;
        }
        result.setId(readLong(payload, "id"));
        result.setDomain(readString(payload, "domain", defaultDomain));
        result.setStatus(readString(payload, "status", null));
        result.setHostRecord(readString(payload, "hostRecord", null));
        result.setMainDomain(readString(payload, "mainDomain", null));
        result.setRecordValue(readString(payload, "recordValue",
                readString(payload, "cname",
                        readString(payload, "cnameDomain",
                                readString(payload, "target", null)))));
        return result;
    }

    private CnameRecordResult emptyCnameRecordResult(String domain) {
        CnameRecordResult result = new CnameRecordResult();
        result.setDomain(domain);
        return result;
    }

    private JSONObject extractRecordPayload(JSONObject response) {
        JSONObject data = extractDataObject(response);
        if (data != null) {
            if (data.containsKey("id") || data.containsKey("domain") || data.containsKey("recordValue") || data.containsKey("hostRecord")) {
                return data;
            }
            JSONObject nested = data.getJSONObject("record");
            if (nested != null) {
                return nested;
            }
            JSONObject entity = data.getJSONObject("entity");
            if (entity != null) {
                return entity;
            }
        }
        if (response.containsKey("id") || response.containsKey("domain") || response.containsKey("recordValue")) {
            return response;
        }
        return data;
    }

    private JSONObject extractDataObject(JSONObject response) {
        if (response == null) {
            return null;
        }
        Object data = response.get("data");
        if (data instanceof JSONObject jsonObject) {
            return jsonObject;
        }
        if (data instanceof String str && JSONUtil.isTypeJSON(str)) {
            return JSONUtil.parseObj(str);
        }
        return null;
    }

    private Long readLong(JSONObject json, String key) {
        if (json == null || !json.containsKey(key)) {
            return null;
        }
        Object value = json.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String readString(JSONObject json, String key, String defaultValue) {
        if (json == null || !json.containsKey(key)) {
            return defaultValue;
        }
        String value = json.getStr(key);
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 500 ? value.substring(0, 500) : value;
    }

    @Data
    public static class CnameRecordResult {
        private Long id;
        private String domain;
        private String status;
        /** Certd 主机记录，相对主域名，例如 _acme-challenge.f */
        private String hostRecord;
        private String mainDomain;
        /** Certd CNAME 目标值 */
        private String recordValue;
    }

    @Data
    public static class CertApplyResult {
        private boolean success;
        private boolean triggered;
        private int code;
        private String message;
        private Long certId;
    }
}
