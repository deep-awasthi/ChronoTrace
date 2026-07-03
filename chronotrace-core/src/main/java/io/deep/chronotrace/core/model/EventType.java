package io.deep.chronotrace.core.model;

public enum EventType {
    REQUEST,
    SECURITY,
    CONTROLLER,
    SERVICE,
    REPOSITORY,
    SQL,
    EXTERNAL_HTTP,
    CACHE,
    SERIALIZATION,
    RESPONSE,
    EXCEPTION,
    CUSTOM
}
