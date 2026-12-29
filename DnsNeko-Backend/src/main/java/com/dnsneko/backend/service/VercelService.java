package com.dnsneko.backend.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dnsneko.backend.exception.BusinessException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Vercel REST API client used by the self-service verification flow.
 * Docs: https://vercel.com/docs/rest-api
 */
@Slf4j
@Service
public class VercelService {

    private static final String API_BASE = "https://api.vercel.com";
    private static final int TIMEOUT_MS = 15000;
    private static final int DEPLOY_TIMEOUT_MS = 120000;
    private static final int DEPLOY_READY_MAX_ATTEMPTS = 60;
    private static final int DEPLOY_READY_INTERVAL_MS = 5000;

    public VercelProject createProject(String token, String name) {
        String url = API_BASE + "/v11/projects";
        JSONObject payload = new JSONObject();
        payload.set("name", name);
        payload.set("framework", null);
        HttpRequest request = HttpRequest.post(url).body(payload.toString());
        JSONObject body = executeJsonRequest(request, token, "创建 Vercel 项目失败");
        VercelProject project = new VercelProject();
        project.setId(body.getStr("id"));
        project.setName(body.getStr("name"));
        if (project.getId() == null || project.getName() == null) {
            throw new BusinessException(500, "创建 Vercel 项目失败：响应缺少项目信息");
        }
        return project;
    }

    public VercelDeployment deployFromZip(String token, String projectId, String projectName, Path zipPath) {
        List<VercelDeploymentFile> files = uploadZipFiles(token, zipPath);
        if (files.isEmpty()) {
            throw new BusinessException(400, "zip 文件中没有可部署的文件");
        }
        String url = API_BASE + "/v13/deployments?skipAutoDetectionConfirmation=1";
        JSONObject payload = new JSONObject();
        payload.set("name", projectName);
        payload.set("project", projectId);
        payload.set("target", "production");
        JSONObject projectSettings = new JSONObject();
        projectSettings.set("framework", null);
        projectSettings.set("buildCommand", null);
        projectSettings.set("devCommand", null);
        projectSettings.set("installCommand", null);
        projectSettings.set("outputDirectory", null);
        payload.set("projectSettings", projectSettings);
        JSONArray fileArray = new JSONArray();
        for (VercelDeploymentFile file : files) {
            JSONObject item = new JSONObject();
            item.set("file", file.getPath());
            item.set("sha", file.getSha());
            fileArray.add(item);
        }
        payload.set("files", fileArray);
        HttpRequest request = HttpRequest.post(url).body(payload.toString()).timeout(DEPLOY_TIMEOUT_MS);
        JSONObject body = executeJsonRequest(request, token, "创建 Vercel 部署失败");
        VercelDeployment deployment = parseDeployment(body);
        waitForDeploymentReady(token, deployment.getId());
        return deployment;
    }

    public String resolveDomainCnameTarget(String token, String domain, String projectId) {
        String url = API_BASE + "/v6/domains/" + domain + "/config?projectIdOrName=" + projectId;
        try {
            JSONObject body = executeJsonRequest(HttpRequest.get(url), token, "获取 Vercel 域名配置失败");
            JSONArray records = body.getJSONArray("recommendedCNAME");
            if (records != null) {
                for (int i = 0; i < records.size(); i++) {
                    JSONObject item = records.getJSONObject(i);
                    if (item == null) continue;
                    String value = item.getStr("value");
                    if (value != null && !value.isBlank()) {
                        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
                    }
                }
            }
            JSONArray configured = body.getJSONArray("configuredBy");
            if (configured != null) {
                for (int i = 0; i < configured.size(); i++) {
                    JSONObject item = configured.getJSONObject(i);
                    if (item == null) continue;
                    String value = item.getStr("value");
                    if (value != null && !value.isBlank()) {
                        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
                    }
                }
            }
        } catch (BusinessException e) {
            log.warn("获取 Vercel 域名 CNAME 配置失败，使用默认值: {}", e.getMessage());
        }
        return "cname.vercel-dns.com";
    }

    private List<VercelDeploymentFile> uploadZipFiles(String token, Path zipPath) {
        Map<String, VercelDeploymentFile> dedup = new HashMap<>();
        try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String normalizedPath = normalizeZipEntryPath(entry.getName());
                if (normalizedPath == null) {
                    continue;
                }
                try (InputStream inputStream = zipFile.getInputStream(entry)) {
                    byte[] content = inputStream.readAllBytes();
                    if (content.length == 0 && !normalizedPath.endsWith(".gitkeep")) {
                        continue;
                    }
                    String sha = sha1Hex(content);
                    uploadFile(token, sha, content);
                    dedup.put(normalizedPath, new VercelDeploymentFile(normalizedPath, sha));
                }
            }
        } catch (IOException e) {
            throw new BusinessException(500, "读取 zip 文件失败：" + e.getMessage());
        }
        return new ArrayList<>(dedup.values());
    }

    private void uploadFile(String token, String sha, byte[] content) {
        String url = API_BASE + "/v2/files";
        try (HttpResponse response = HttpRequest.post(url)
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/octet-stream")
                .header("x-vercel-digest", sha)
                .body(content)
                .timeout(DEPLOY_TIMEOUT_MS)
                .execute()) {
            if (response.isOk() || response.getStatus() == 409) {
                return;
            }
            String message = parseErrorMessage(response.body());
            if (message == null || message.isBlank()) {
                message = "上传文件到 Vercel 失败（HTTP " + response.getStatus() + "）";
            }
            throw new BusinessException(500, message);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "上传文件到 Vercel 失败：" + e.getMessage());
        }
    }

    private void waitForDeploymentReady(String token, String deploymentId) {
        for (int attempt = 0; attempt < DEPLOY_READY_MAX_ATTEMPTS; attempt++) {
            VercelDeployment deployment = getDeployment(token, deploymentId);
            String state = deployment.getReadyState();
            if ("READY".equalsIgnoreCase(state)) {
                return;
            }
            if ("ERROR".equalsIgnoreCase(state) || "CANCELED".equalsIgnoreCase(state)) {
                throw new BusinessException(500, "Vercel 部署失败，状态：" + state);
            }
            try {
                Thread.sleep(DEPLOY_READY_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(500, "等待 Vercel 部署完成被中断");
            }
        }
        throw new BusinessException(500, "等待 Vercel 部署完成超时");
    }

    public VercelDeployment getDeployment(String token, String deploymentId) {
        String url = API_BASE + "/v13/deployments/" + deploymentId;
        JSONObject body = executeJsonRequest(HttpRequest.get(url), token, "获取 Vercel 部署状态失败");
        return parseDeployment(body);
    }

    private VercelDeployment parseDeployment(JSONObject body) {
        VercelDeployment deployment = new VercelDeployment();
        deployment.setId(body.getStr("id"));
        deployment.setUrl(body.getStr("url"));
        deployment.setReadyState(body.getStr("readyState"));
        return deployment;
    }

    private String normalizeZipEntryPath(String entryName) {
        if (entryName == null || entryName.isBlank()) {
            return null;
        }
        String normalized = entryName.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.isBlank() || normalized.contains("__MACOSX") || normalized.endsWith("/")) {
            return null;
        }
        return normalized;
    }

    private String sha1Hex(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(content);
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new BusinessException(500, "计算文件摘要失败");
        }
    }

    public List<VercelProject> listProjects(String token) {
        List<VercelProject> projects = new ArrayList<>();
        String until = null;
        int safetyLimit = 0;
        while (safetyLimit++ < 50) {
            String url = API_BASE + "/v9/projects?limit=100";
            if (until != null) {
                url += "&until=" + until;
            }
            JSONObject body = executeJsonRequest(HttpRequest.get(url), token, "获取项目列表失败");
            JSONArray arr = body.getJSONArray("projects");
            if (arr != null) {
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject item = arr.getJSONObject(i);
                    VercelProject project = new VercelProject();
                    project.setId(item.getStr("id"));
                    project.setName(item.getStr("name"));
                    if (project.getId() != null && project.getName() != null) {
                        projects.add(project);
                    }
                }
            }
            JSONObject pagination = body.getJSONObject("pagination");
            if (pagination == null) {
                break;
            }
            Long nextUntil = pagination.getLong("next");
            if (nextUntil == null) {
                break;
            }
            until = String.valueOf(nextUntil);
        }
        return projects;
    }

    public VercelDomainResult addProjectDomain(String token, String projectId, String domain) {
        String url = API_BASE + "/v10/projects/" + projectId + "/domains";
        JSONObject payload = new JSONObject();
        payload.set("name", domain);
        HttpRequest request = HttpRequest.post(url).body(payload.toString());
        JSONObject body = executeJsonRequest(request, token, "向 Vercel 项目添加域名失败");
        return parseDomainResult(body);
    }

    public VercelDomainResult verifyProjectDomain(String token, String projectId, String domain) {
        String url = API_BASE + "/v9/projects/" + projectId + "/domains/" + domain + "/verify";
        HttpRequest request = HttpRequest.post(url).body("{}");
        JSONObject body = executeJsonRequest(request, token, "Vercel 域名验证请求失败");
        return parseDomainResult(body);
    }

    public void removeProjectDomain(String token, String projectId, String domain) {
        String url = API_BASE + "/v9/projects/" + projectId + "/domains/" + domain;
        try (HttpResponse response = applyAuth(HttpRequest.delete(url), token).execute()) {
            if (!response.isOk() && response.getStatus() != 404) {
                log.warn("Vercel 删除项目域名失败 status={} body={}", response.getStatus(), response.body());
            }
        } catch (Exception e) {
            log.warn("Vercel 删除项目域名异常: {}", e.getMessage());
        }
    }

    private JSONObject executeJsonRequest(HttpRequest request, String token, String defaultMessage) {
        try (HttpResponse response = applyAuth(request, token).execute()) {
            String responseBody = response.body();
            if (!response.isOk()) {
                String message = parseErrorMessage(responseBody);
                if (message == null || message.isBlank()) {
                    message = defaultMessage + "（HTTP " + response.getStatus() + "）";
                }
                int status = response.getStatus();
                if (status == 401 || status == 403) {
                    throw new BusinessException(400, "Vercel Token 无效或权限不足：" + message);
                }
                throw new BusinessException(400, message);
            }
            if (responseBody == null || responseBody.isBlank()) {
                return new JSONObject();
            }
            return JSONUtil.parseObj(responseBody);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, defaultMessage + "：" + e.getMessage());
        }
    }

    private HttpRequest applyAuth(HttpRequest request, String token) {
        return request
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .timeout(TIMEOUT_MS);
    }

    private String parseErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(responseBody);
            JSONObject error = obj.getJSONObject("error");
            if (error != null) {
                String message = error.getStr("message");
                if (message != null && !message.isBlank()) {
                    return message;
                }
                String code = error.getStr("code");
                if (code != null && !code.isBlank()) {
                    return code;
                }
            }
            String message = obj.getStr("message");
            if (message != null && !message.isBlank()) {
                return message;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private VercelDomainResult parseDomainResult(JSONObject body) {
        VercelDomainResult result = new VercelDomainResult();
        result.setName(body.getStr("name"));
        result.setApexName(body.getStr("apexName"));
        result.setProjectId(body.getStr("projectId"));
        Boolean verified = body.getBool("verified");
        result.setVerified(Boolean.TRUE.equals(verified));
        JSONArray verification = body.getJSONArray("verification");
        if (verification != null && !verification.isEmpty()) {
            List<VercelVerificationChallenge> list = new ArrayList<>();
            for (int i = 0; i < verification.size(); i++) {
                JSONObject item = verification.getJSONObject(i);
                if (item == null) continue;
                VercelVerificationChallenge challenge = new VercelVerificationChallenge();
                challenge.setType(item.getStr("type"));
                challenge.setDomain(item.getStr("domain"));
                challenge.setValue(item.getStr("value"));
                challenge.setReason(item.getStr("reason"));
                list.add(challenge);
            }
            result.setVerification(list);
        }
        return result;
    }

    @Data
    public static class VercelDeployment {
        private String id;
        private String url;
        private String readyState;
    }

    @Data
    public static class VercelDeploymentFile {
        private final String path;
        private final String sha;
    }

    @Data
    public static class VercelProject {
        private String id;
        private String name;
    }

    @Data
    public static class VercelDomainResult {
        private String name;
        private String apexName;
        private String projectId;
        private boolean verified;
        private List<VercelVerificationChallenge> verification;
    }

    @Data
    public static class VercelVerificationChallenge {
        private String type;
        private String domain;
        private String value;
        private String reason;
    }
}
