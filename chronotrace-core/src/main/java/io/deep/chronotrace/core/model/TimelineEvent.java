package io.deep.chronotrace.core.model;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class TimelineEvent {
    private String id;
    private String traceId;
    private Instant timestamp;
    private EventType type;
    private String component;
    private String operation;
    private long durationNanos;
    private EventStatus status;
    private Map<String, Object> details;
    private String exceptionType;
    private String exceptionMessage;
    private String stackTrace;

    public TimelineEvent() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = Instant.now();
        this.status = EventStatus.SUCCESS;
        this.details = new LinkedHashMap<>();
    }

    public static Builder builder(EventType type, String component, String operation) {
        return new Builder(type, component, operation);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public EventType getType() {
        return type;
    }

    public void setType(EventType type) {
        this.type = type;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public long getDurationNanos() {
        return durationNanos;
    }

    public void setDurationNanos(long durationNanos) {
        this.durationNanos = durationNanos;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public Map<String, Object> getDetails() {
        return details;
    }

    public void setDetails(Map<String, Object> details) {
        this.details = details == null ? new LinkedHashMap<>() : new LinkedHashMap<>(details);
    }

    public String getExceptionType() {
        return exceptionType;
    }

    public void setExceptionType(String exceptionType) {
        this.exceptionType = exceptionType;
    }

    public String getExceptionMessage() {
        return exceptionMessage;
    }

    public void setExceptionMessage(String exceptionMessage) {
        this.exceptionMessage = exceptionMessage;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public void setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
    }

    public static final class Builder {
        private final TimelineEvent event = new TimelineEvent();

        private Builder(EventType type, String component, String operation) {
            event.setType(type);
            event.setComponent(component);
            event.setOperation(operation);
        }

        public Builder traceId(String traceId) {
            event.setTraceId(traceId);
            return this;
        }

        public Builder durationNanos(long durationNanos) {
            event.setDurationNanos(durationNanos);
            return this;
        }

        public Builder status(EventStatus status) {
            event.setStatus(status);
            return this;
        }

        public Builder detail(String key, Object value) {
            event.getDetails().put(key, value);
            return this;
        }

        public Builder exception(Throwable throwable, String stackTrace) {
            if (throwable != null) {
                event.setStatus(EventStatus.ERROR);
                event.setExceptionType(throwable.getClass().getName());
                event.setExceptionMessage(throwable.getMessage());
                event.setStackTrace(stackTrace);
            }
            return this;
        }

        public TimelineEvent build() {
            return event;
        }
    }
}
