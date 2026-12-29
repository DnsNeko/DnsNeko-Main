package com.dnsneko.backend.util;



import cn.hutool.crypto.digest.DigestUtil;

import org.springframework.util.StringUtils;



import java.time.LocalDate;

import java.time.format.DateTimeFormatter;



public final class ExternalDomainVerifyUtil {



    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;



    private ExternalDomainVerifyUtil() {

    }



    public static String computeVerifyValue(String domain, String username) {

        return computeVerifyValue(domain, LocalDate.now(), username);

    }



    public static String computeVerifyValue(String domain, LocalDate date, String username) {

        String normalized = ExternalDomainNameUtil.normalizeDomain(domain);

        String normalizedUsername = normalizeUsername(username);

        return DigestUtil.sha256Hex(date.format(DATE_FORMAT) + normalized + normalizedUsername);

    }



    private static String normalizeUsername(String username) {

        if (!StringUtils.hasText(username)) {

            return "";

        }

        return username.trim().toLowerCase();

    }

}


