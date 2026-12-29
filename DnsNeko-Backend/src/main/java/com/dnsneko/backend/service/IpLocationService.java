package com.dnsneko.backend.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dnsneko.backend.config.RedisCacheConfig;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class IpLocationService {

    private static final String LOOKUP_URL = "https://ip9.com.cn/get";
    private static final String UNKNOWN = "未知";
    private static final Logger log = LoggerFactory.getLogger(IpLocationService.class);
    private final CacheManager cacheManager;

    public IpLocationService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    public String resolveLocation(String ip) {
        LocationDetail detail = resolveLocationDetail(ip);
        return detail.valid() ? detail.getDisplayText() : UNKNOWN;
    }

    @Cacheable(cacheNames = RedisCacheConfig.IP_LOCATION_CACHE, key = "#root.target.buildValidCacheKey(#ip)", unless = "#result == null || !#result.valid()")
    public LocationDetail resolveLocationDetail(String ip) {
        String normalizedIp = normalizeIp(ip);
        LocationDetail cachedUnknown = getCachedUnknown(normalizedIp);
        if (cachedUnknown != null) {
            return cachedUnknown;
        }
        if (!StringUtils.hasText(normalizedIp) || !isPublicIp(normalizedIp)) {
            LocationDetail detail = LocationDetail.unknown();
            cacheUnknown(normalizedIp, detail);
            return detail;
        }

        try (HttpResponse response = HttpRequest.get(LOOKUP_URL)
                .form("ip", normalizedIp)
                .timeout(3000)
                .execute()) {
            if (response.getStatus() != 200) {
                return cacheUnknown(normalizedIp, LocationDetail.unknown());
            }
            JSONObject body = JSONUtil.parseObj(response.body());
            if (body.getInt("ret", 0) != 200) {
                return cacheUnknown(normalizedIp, LocationDetail.unknown());
            }
            JSONObject data = body.getJSONObject("data");
            if (data == null) {
                return cacheUnknown(normalizedIp, LocationDetail.unknown());
            }
            LocationDetail detail = buildLocationDetail(data);
            if (!detail.valid()) {
                return cacheUnknown(normalizedIp, detail);
            }
            evictUnknownCache(normalizedIp);
            return detail;
        } catch (Exception e) {
            log.warn("Failed to resolve ip location for {}: {}", normalizedIp, e.getMessage());
            return cacheUnknown(normalizedIp, LocationDetail.unknown());
        }
    }

    public String buildValidCacheKey(String ip) {
        return normalizeIp(ip);
    }

    public boolean hasCachedLocation(String ip) {
        String normalizedIp = normalizeIp(ip);
        return hasCachedValidLocationInternal(normalizedIp) || getCachedUnknown(normalizedIp) != null;
    }

    public boolean hasCachedValidLocation(String ip) {
        return hasCachedValidLocationInternal(normalizeIp(ip));
    }

    private boolean hasCachedValidLocationInternal(String normalizedIp) {
        if (!StringUtils.hasText(normalizedIp)) {
            return false;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.IP_LOCATION_CACHE);
        if (cache == null) {
            return false;
        }
        return cache.get(normalizedIp) != null;
    }

    private LocationDetail getCachedUnknown(String normalizedIp) {
        if (!StringUtils.hasText(normalizedIp)) {
            return null;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.IP_LOCATION_UNKNOWN_CACHE);
        if (cache == null) {
            return null;
        }
        Cache.ValueWrapper wrapper = cache.get(normalizedIp);
        if (wrapper == null) {
            return null;
        }
        Object value = wrapper.get();
        return value instanceof LocationDetail ? (LocationDetail) value : null;
    }

    private LocationDetail cacheUnknown(String normalizedIp, LocationDetail detail) {
        if (!StringUtils.hasText(normalizedIp) || detail == null) {
            return detail;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.IP_LOCATION_UNKNOWN_CACHE);
        if (cache != null) {
            cache.put(normalizedIp, detail);
        }
        return detail;
    }

    private void evictUnknownCache(String normalizedIp) {
        if (!StringUtils.hasText(normalizedIp)) {
            return;
        }
        Cache cache = cacheManager.getCache(RedisCacheConfig.IP_LOCATION_UNKNOWN_CACHE);
        if (cache != null) {
            cache.evict(normalizedIp);
        }
    }

    private LocationDetail buildLocationDetail(JSONObject data) {
        LocationDetail detail = new LocationDetail();
        detail.setCountry(defaultText(data.getStr("country")));
        detail.setProvince(defaultText(data.getStr("prov")));
        detail.setCity(defaultText(data.getStr("city")));
        detail.setDistrict(defaultText(data.getStr("area")));
        detail.setIsp(defaultText(data.getStr("isp")));
        detail.setIpType(defaultText(data.getStr("ip_type")));
        String region = joinNonBlank(
                detail.getCountry(),
                detail.getProvince(),
                detail.getCity(),
                detail.getDistrict()
        );
        if (!StringUtils.hasText(region)) {
            region = UNKNOWN;
        }
        detail.setDisplayName(region);
        detail.setDisplayText(region + " | " + detail.getIsp() + " | " + detail.getIpType());
        detail.setLongitude(parseCoordinate(data, "lng", "lon", "longitude"));
        detail.setLatitude(parseCoordinate(data, "lat", "latitude"));
        return detail;
    }

    private String joinNonBlank(String... values) {
        List<String> parts = new ArrayList<>();
        for (String value : values) {
            if (StringUtils.hasText(value) && !parts.contains(value.trim())) {
                parts.add(value.trim());
            }
        }
        return String.join("", parts);
    }

    private String defaultText(String value) {
        return StringUtils.hasText(value) ? value.trim() : UNKNOWN;
    }

    private double parseCoordinate(JSONObject data, String... keys) {
        for (String key : keys) {
            Object value = data.get(key);
            if (value == null) {
                continue;
            }
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return Double.NaN;
            }
        }
        return Double.NaN;
    }

    private String normalizeIp(String ip) {
        if (!StringUtils.hasText(ip)) {
            return "";
        }
        String normalized = ip.trim();
        if (normalized.startsWith("[") && normalized.endsWith("]")) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        if (normalized.startsWith("::ffff:")) {
            normalized = normalized.substring(7);
        }
        return normalized;
    }

    private boolean isPublicIp(String ip) {
        String lowerIp = ip.toLowerCase(Locale.ROOT);
        if ("127.0.0.1".equals(lowerIp) || "localhost".equals(lowerIp) || "::1".equals(lowerIp)
                || "0:0:0:0:0:0:0:1".equals(lowerIp) || "0.0.0.0".equals(lowerIp)) {
            return false;
        }
        if (lowerIp.startsWith("192.168.") || lowerIp.startsWith("10.") || lowerIp.startsWith("169.254.")) {
            return false;
        }
        if (lowerIp.startsWith("172.")) {
            String[] parts = lowerIp.split("\\.");
            if (parts.length > 1) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    if (second >= 16 && second <= 31) {
                        return false;
                    }
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
        }
        return !lowerIp.startsWith("fe80:")
                && !lowerIp.startsWith("fc")
                && !lowerIp.startsWith("fd");
    }

    public static class LocationDetail {
        private String country;
        private String province;
        private String city;
        private String district;
        private String isp;
        private String ipType;
        private String displayName;
        private String displayText;
        private double longitude;
        private double latitude;

        public static LocationDetail unknown() {
            LocationDetail detail = new LocationDetail();
            detail.setCountry(UNKNOWN);
            detail.setProvince(UNKNOWN);
            detail.setCity(UNKNOWN);
            detail.setDistrict(UNKNOWN);
            detail.setIsp(UNKNOWN);
            detail.setIpType(UNKNOWN);
            detail.setDisplayName(UNKNOWN);
            detail.setDisplayText(UNKNOWN);
            detail.setLongitude(Double.NaN);
            detail.setLatitude(Double.NaN);
            return detail;
        }

        public boolean valid() {
            return !Double.isNaN(longitude) && !Double.isNaN(latitude);
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }

        public String getProvince() {
            return province;
        }

        public void setProvince(String province) {
            this.province = province;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getDistrict() {
            return district;
        }

        public void setDistrict(String district) {
            this.district = district;
        }

        public String getIsp() {
            return isp;
        }

        public void setIsp(String isp) {
            this.isp = isp;
        }

        public String getIpType() {
            return ipType;
        }

        public void setIpType(String ipType) {
            this.ipType = ipType;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayText() {
            return displayText;
        }

        public void setDisplayText(String displayText) {
            this.displayText = displayText;
        }

        public double getLongitude() {
            return longitude;
        }

        public void setLongitude(double longitude) {
            this.longitude = longitude;
        }

        public double getLatitude() {
            return latitude;
        }

        public void setLatitude(double latitude) {
            this.latitude = latitude;
        }
    }
}
