package io.deep.chronotrace.storage;

import io.deep.chronotrace.core.model.EventStatus;
import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;

import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryTimelineStorage implements TimelineStorage {
    private final int maxEntries;
    private final Map<String, TraceTimeline> timelines;

    public InMemoryTimelineStorage(int maxEntries) {
        this.maxEntries = maxEntries;
        this.timelines = new LinkedHashMap<>(128, 0.75f, true);
    }

    @Override
    public synchronized void save(TraceTimeline timeline) {
        timelines.put(timeline.getTraceId(), timeline.snapshot());
        while (timelines.size() > maxEntries) {
            timelines.remove(timelines.keySet().iterator().next());
        }
    }

    @Override
    public synchronized Optional<TraceTimeline> findByTraceId(String traceId) {
        return Optional.ofNullable(timelines.get(traceId)).map(TraceTimeline::snapshot);
    }

    @Override
    public synchronized List<TraceTimeline> search(TraceSearchCriteria criteria, int limit) {
        return timelines.values().stream()
                .map(TraceTimeline::snapshot)
                .filter(timeline -> matches(timeline, criteria))
                .sorted(Comparator.comparing(TraceTimeline::getStartedAt).reversed())
                .limit(limit)
                .toList();
    }

    private boolean matches(TraceTimeline timeline, TraceSearchCriteria criteria) {
        if (criteria == null) {
            return true;
        }
        if (criteria.traceId() != null && !timeline.getTraceId().contains(criteria.traceId())) {
            return false;
        }
        if (criteria.uri() != null && (timeline.getRequest() == null || !timeline.getRequest().getUri().contains(criteria.uri()))) {
            return false;
        }
        if (criteria.user() != null && (timeline.getRequest() == null || !criteria.user().equals(timeline.getRequest().getUser()))) {
            return false;
        }
        if (criteria.method() != null && (timeline.getRequest() == null || !criteria.method().equalsIgnoreCase(timeline.getRequest().getMethod()))) {
            return false;
        }
        if (criteria.statusCode() != null && (timeline.getResponse() == null || !criteria.statusCode().equals(timeline.getResponse().getStatus()))) {
            return false;
        }
        if (criteria.exception() != null && criteria.exception() != (timeline.getStatus() == EventStatus.ERROR)) {
            return false;
        }
        if (criteria.from() != null && timeline.getStartedAt().isBefore(criteria.from())) {
            return false;
        }
        if (criteria.to() != null && timeline.getStartedAt().isAfter(criteria.to())) {
            return false;
        }
        return criteria.minDurationMillis() == null
                || timeline.getCompletedAt() == null
                || Duration.between(timeline.getStartedAt(), timeline.getCompletedAt()).toMillis() >= criteria.minDurationMillis();
    }
}
