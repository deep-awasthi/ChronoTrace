package io.deep.chronotrace.core.sanitizer;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class SensitiveDataSanitizer {
    public static final String MASK = "***MASKED***";
    private static final Set<String> SENSITIVE_NAMES = Set.of(
            "password", "passwd", "pwd", "authorization", "cookie", "set-cookie",
            "jwt", "token", "access_token", "refresh_token", "api-key", "apikey",
            "x-api-key", "secret", "client_secret", "privatekey"
    );
    private static final Pattern INLINE_SECRET = Pattern.compile(
            "(?i)([\"']?(password|authorization|jwt|token|api[-_]?key|secret|cookie)[\"']?\\s*[:=]\\s*[\"']?)([^,\"'}\\s]+)([\"']?)");

    private final int maxBodySizeBytes;

    public SensitiveDataSanitizer(int maxBodySizeBytes) {
        this.maxBodySizeBytes = maxBodySizeBytes;
    }

    public Map<String, String> sanitizeHeaders(Map<String, String> headers) {
        Map<String, String> sanitized = new LinkedHashMap<>();
        headers.forEach((key, value) -> sanitized.put(key, isSensitiveName(key) ? MASK : truncate(value)));
        return sanitized;
    }

    public Object sanitizeObject(Object value) {
        if (value == null || value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) {
            return value;
        }
        if (value instanceof CharSequence text) {
            return sanitizeText(text.toString());
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sanitized = new LinkedHashMap<>();
            map.forEach((key, entryValue) -> {
                String name = String.valueOf(key);
                sanitized.put(name, isSensitiveName(name) ? MASK : sanitizeObject(entryValue));
            });
            return sanitized;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::sanitizeObject).toList();
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            Object[] sanitized = new Object[length];
            for (int index = 0; index < length; index++) {
                sanitized[index] = sanitizeObject(Array.get(value, index));
            }
            return sanitized;
        }
        if (value.getClass().getPackageName().startsWith("java.")) {
            return sanitizeText(String.valueOf(value));
        }
        return sanitizePojo(value);
    }

    public String sanitizeText(String text) {
        if (text == null) {
            return null;
        }
        return truncate(INLINE_SECRET.matcher(text).replaceAll("$1" + MASK + "$4"));
    }

    private Map<String, Object> sanitizePojo(Object value) {
        Map<String, Object> sanitized = new LinkedHashMap<>();
        Class<?> type = value.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    sanitized.put(field.getName(), isSensitiveName(field.getName()) ? MASK : sanitizeObject(field.get(value)));
                } catch (RuntimeException | IllegalAccessException ignored) {
                    sanitized.put(field.getName(), "<unavailable>");
                }
            }
            type = type.getSuperclass();
        }
        return sanitized;
    }

    private boolean isSensitiveName(String name) {
        String normalized = name == null ? "" : name.toLowerCase().replace("_", "-");
        return SENSITIVE_NAMES.contains(normalized) || SENSITIVE_NAMES.stream().anyMatch(normalized::contains);
    }

    private String truncate(String value) {
        if (value == null || value.length() <= maxBodySizeBytes) {
            return value;
        }
        return value.substring(0, maxBodySizeBytes) + "...<truncated>";
    }
}
