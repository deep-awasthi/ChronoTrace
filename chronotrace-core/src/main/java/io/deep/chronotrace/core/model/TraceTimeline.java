package io.deep.chronotrace.core.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public final class TraceTimeline {
    private String traceId;
    private Instant startedAt;
    private Instant completedAt;
    private HttpExchange request;
    private HttpExchange response;
    private List<TimelineEvent> events;
    private Map<String, Long> metricsNanos;
    private EventStatus status;

    public TraceTimeline() {
        this.traceId = UUID.randomUUID().toString();
        this.startedAt = Instant.now();
        this.events = new CopyOnWriteArrayList<>();
        this.metricsNanos = new LinkedHashMap<>();
        this.status = EventStatus.SUCCESS;
    }

    public static TraceTimeline start() {
        return new TraceTimeline();
    }

    public void addEvent(TimelineEvent event) {
        event.setTraceId(traceId);
        events.add(event);
        metricsNanos.merge(event.getType().name(), event.getDurationNanos(), Long::sum);
        if (event.getStatus() == EventStatus.ERROR) {
            status = EventStatus.ERROR;
        }
    }

    public void complete() {
        completedAt = Instant.now();
        metricsNanos.put("TOTAL", Duration.between(startedAt, completedAt).toNanos());
    }

    public List<TimelineEvent> orderedEvents() {
        return events.stream()
                .sorted(Comparator.comparing(TimelineEvent::getTimestamp))
                .toList();
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public HttpExchange getRequest() {
        return request;
    }

    public void setRequest(HttpExchange request) {
        this.request = request;
    }

    public HttpExchange getResponse() {
        return response;
    }

    public void setResponse(HttpExchange response) {
        this.response = response;
    }

    public List<TimelineEvent> getEvents() {
        return events;
    }

    public void setEvents(List<TimelineEvent> events) {
        this.events = new CopyOnWriteArrayList<>(events == null ? List.of() : events);
    }

    public Map<String, Long> getMetricsNanos() {
        return metricsNanos;
    }

    public void setMetricsNanos(Map<String, Long> metricsNanos) {
        this.metricsNanos = metricsNanos == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metricsNanos);
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    public TraceTimeline snapshot() {
        TraceTimeline copy = new TraceTimeline();
        copy.setTraceId(traceId);
        copy.setStartedAt(startedAt);
        copy.setCompletedAt(completedAt);
        copy.setRequest(request);
        copy.setResponse(response);
        copy.setEvents(new ArrayList<>(events));
        copy.setMetricsNanos(metricsNanos);
        copy.setStatus(status);
        return copy;
    }
}
