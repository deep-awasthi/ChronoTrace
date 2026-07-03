package io.deep.chronotrace.storage;

import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;

import java.util.List;
import java.util.Optional;

public interface TimelineStorage {
    void save(TraceTimeline timeline);

    Optional<TraceTimeline> findByTraceId(String traceId);

    List<TraceTimeline> search(TraceSearchCriteria criteria, int limit);

    default List<TraceTimeline> recent(int limit) {
        return search(new TraceSearchCriteria(null, null, null, null, null, null, null, null, null), limit);
    }
}
