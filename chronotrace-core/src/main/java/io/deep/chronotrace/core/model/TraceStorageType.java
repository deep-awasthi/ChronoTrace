package io.deep.chronotrace.core.model;

public enum TraceStorageType {
    INMEMORY,
    POSTGRES,
    REDIS;

    public static TraceStorageType from(String value) {
        if (value == null || value.isBlank()) {
            return INMEMORY;
        }
        return TraceStorageType.valueOf(value.trim().replace("-", "").toUpperCase());
    }
}
