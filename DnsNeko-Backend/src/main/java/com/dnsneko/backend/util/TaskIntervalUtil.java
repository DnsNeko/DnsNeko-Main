package com.dnsneko.backend.util;

import com.dnsneko.backend.exception.BusinessException;
import org.springframework.util.StringUtils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析批量任务执行间隔，支持固定值与随机区间。
 * 示例：10s、2m、1h、30s-2m、1h-2h
 */
public final class TaskIntervalUtil {

    private static final Pattern DURATION_PATTERN = Pattern.compile("^(\\d+)(s|m|h)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern RANGE_PATTERN = Pattern.compile(
            "^(\\d+)(s|m|h)\\s*-\\s*(\\d+)(s|m|h)$", Pattern.CASE_INSENSITIVE);

    private TaskIntervalUtil() {
    }

    public static String normalize(String expression) {
        if (!StringUtils.hasText(expression)) {
            return "";
        }
        String trimmed = expression.trim().toLowerCase().replaceAll("\\s+", "");
        validate(trimmed);
        return trimmed;
    }

    public static void validate(String expression) {
        if (!StringUtils.hasText(expression)) {
            return;
        }
        String trimmed = expression.trim().toLowerCase().replaceAll("\\s+", "");
        if (DURATION_PATTERN.matcher(trimmed).matches()) {
            parseSingleMillis(trimmed);
            return;
        }
        Matcher rangeMatcher = RANGE_PATTERN.matcher(trimmed);
        if (rangeMatcher.matches()) {
            long min = toMillis(Long.parseLong(rangeMatcher.group(1)), rangeMatcher.group(2));
            long max = toMillis(Long.parseLong(rangeMatcher.group(3)), rangeMatcher.group(4));
            if (min <= 0 || max <= 0) {
                throw new BusinessException(400, "任务执行间隔必须大于 0");
            }
            if (min > max) {
                throw new BusinessException(400, "任务执行间隔最小值不能大于最大值");
            }
            return;
        }
        throw new BusinessException(400, "任务执行间隔格式无效，示例：10s、30s-2m、1h-2h");
    }

    /**
     * 根据配置解析本次应等待的毫秒数；空配置返回 0。
     */
    public static long resolveDelayMillis(String expression) {
        if (!StringUtils.hasText(expression)) {
            return 0L;
        }
        String trimmed = expression.trim().toLowerCase().replaceAll("\\s+", "");
        if (DURATION_PATTERN.matcher(trimmed).matches()) {
            return parseSingleMillis(trimmed);
        }
        Matcher rangeMatcher = RANGE_PATTERN.matcher(trimmed);
        if (rangeMatcher.matches()) {
            long min = toMillis(Long.parseLong(rangeMatcher.group(1)), rangeMatcher.group(2));
            long max = toMillis(Long.parseLong(rangeMatcher.group(3)), rangeMatcher.group(4));
            if (min > max) {
                long tmp = min;
                min = max;
                max = tmp;
            }
            if (min == max) {
                return min;
            }
            return ThreadLocalRandom.current().nextLong(min, max + 1);
        }
        throw new BusinessException(400, "任务执行间隔格式无效：" + expression);
    }

    public static String formatDuration(long millis) {
        if (millis <= 0) {
            return "0秒";
        }
        long totalSeconds = (millis + 999) / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("小时");
        }
        if (minutes > 0) {
            sb.append(minutes).append("分钟");
        }
        if (seconds > 0 || sb.length() == 0) {
            sb.append(seconds).append("秒");
        }
        return sb.toString();
    }

    private static long parseSingleMillis(String expression) {
        Matcher matcher = DURATION_PATTERN.matcher(expression);
        if (!matcher.matches()) {
            throw new BusinessException(400, "任务执行间隔格式无效：" + expression);
        }
        long millis = toMillis(Long.parseLong(matcher.group(1)), matcher.group(2));
        if (millis <= 0) {
            throw new BusinessException(400, "任务执行间隔必须大于 0");
        }
        return millis;
    }

    private static long toMillis(long value, String unit) {
        return switch (unit.toLowerCase()) {
            case "s" -> value * 1000L;
            case "m" -> value * 60_000L;
            case "h" -> value * 3_600_000L;
            default -> throw new BusinessException(400, "不支持的时间单位：" + unit);
        };
    }
}
