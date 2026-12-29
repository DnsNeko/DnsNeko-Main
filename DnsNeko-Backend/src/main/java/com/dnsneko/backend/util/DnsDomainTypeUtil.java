package com.dnsneko.backend.util;

import com.dnsneko.backend.exception.BusinessException;

public final class DnsDomainTypeUtil {

    public static final String INTERNAL = "internal";
    public static final String EXTERNAL = "external";
    public static final String ALL = "all";

    private DnsDomainTypeUtil() {
    }

    public static boolean isExternal(String domainType) {
        return EXTERNAL.equalsIgnoreCase(domainType);
    }

    /** DNS 记录操作：未指定时默认站内域名 */
    public static String normalizeOperationType(String domainType) {
        if (domainType == null || domainType.isBlank() || INTERNAL.equalsIgnoreCase(domainType)) {
            return INTERNAL;
        }
        if (EXTERNAL.equalsIgnoreCase(domainType)) {
            return EXTERNAL;
        }
        throw new BusinessException(400, "domainType 无效，可选值：internal、external");
    }

    /** 域名列表：未指定时默认仅站内域名 */
    public static String normalizeListScope(String domainType) {
        if (domainType == null || domainType.isBlank() || INTERNAL.equalsIgnoreCase(domainType)) {
            return INTERNAL;
        }
        if (EXTERNAL.equalsIgnoreCase(domainType)) {
            return EXTERNAL;
        }
        if (ALL.equalsIgnoreCase(domainType)) {
            return ALL;
        }
        throw new BusinessException(400, "domainType 无效，可选值：internal、external、all");
    }
}
