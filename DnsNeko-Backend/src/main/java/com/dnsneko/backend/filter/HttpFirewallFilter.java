package com.dnsneko.backend.filter;

import com.dnsneko.backend.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.web.firewall.FirewalledRequest;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class HttpFirewallFilter extends OncePerRequestFilter {

    private static final String ERROR_CODE = "HTTP_FIREWALL_REJECTED";

    private final HttpFirewall httpFirewall;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        FirewalledRequest firewalledRequest;
        try {
            firewalledRequest = httpFirewall.getFirewalledRequest(request);
        } catch (RequestRejectedException ex) {
            log.warn("HTTP firewall rejected request: method={}, uri={}, query={}, reason={}",
                    request.getMethod(), request.getRequestURI(), request.getQueryString(), ex.getMessage());
            writeRejectedResponse(response);
            return;
        }

        HttpServletResponse firewalledResponse = httpFirewall.getFirewalledResponse(response);
        try {
            filterChain.doFilter(firewalledRequest, firewalledResponse);
        } finally {
            firewalledRequest.reset();
        }
    }

    private void writeRejectedResponse(HttpServletResponse response) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Result.error(400, ERROR_CODE, "请求被安全策略拒绝"));
    }
}
