package com.dnsneko.backend.service;

import com.dnsneko.backend.exception.BusinessException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MessageTemplateService {

    private static final String TEMPLATE_FILE = "notification-templates.json";
    private static final Set<String> RAW_HTML_VARIABLES = Set.of("parentWarning");

    private final ObjectMapper objectMapper;

    private volatile Map<String, MessageTemplate> templateCache;

    public RenderedMessage render(String key, Map<String, ?> variables) {
        MessageTemplate template = getTemplates().get(key);
        if (template == null) {
            throw new BusinessException(500, "消息模板不存在: " + key);
        }
        Map<String, ?> safeVariables = variables == null ? Collections.emptyMap() : variables;
        return new RenderedMessage(
                applyVariables(template.getType(), safeVariables),
                applyVariables(template.getTitle(), safeVariables),
                applyVariables(template.getContent(), safeVariables)
        );
    }

    private Map<String, MessageTemplate> getTemplates() {
        if (templateCache == null) {
            synchronized (this) {
                if (templateCache == null) {
                    templateCache = loadTemplates();
                }
            }
        }
        return templateCache;
    }

    private Map<String, MessageTemplate> loadTemplates() {
        try (InputStream inputStream = new ClassPathResource(TEMPLATE_FILE).getInputStream()) {
            Map<String, MessageTemplate> templates = objectMapper.readValue(
                    inputStream,
                    new TypeReference<LinkedHashMap<String, MessageTemplate>>() {
                    }
            );
            return templates == null ? Collections.emptyMap() : templates;
        } catch (Exception e) {
            throw new BusinessException(500, "加载消息模板配置失败: " + e.getMessage());
        }
    }

    private String applyVariables(String template, Map<String, ?> variables) {
        String content = template == null ? "" : template;
        for (Map.Entry<String, ?> entry : variables.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            Object value = entry.getValue();
            content = content.replace(placeholder, value == null ? "" : stringify(entry.getKey(), value));
        }
        return content;
    }

    private String stringify(String key, Object value) {
        if (RAW_HTML_VARIABLES.contains(key)) {
            return value == null ? "" : value.toString();
        }
        return stringify(value);
    }

    private String stringify(Object value) {
        if (value instanceof CharSequence) {
            return HtmlUtils.htmlEscape(value.toString());
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return HtmlUtils.htmlEscape(String.valueOf(value));
    }

    @Data
    public static class MessageTemplate {
        private String type;
        private String title;
        private String content;
    }

    public record RenderedMessage(String type, String title, String content) {
    }
}
