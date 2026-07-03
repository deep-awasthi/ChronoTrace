package io.deep.chronotrace.storage;

import io.deep.chronotrace.core.model.HttpExchange;
import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTimelineStorageTest {
    @Test
    void savesAndSearchesTimelines() {
        InMemoryTimelineStorage storage = new InMemoryTimelineStorage(10);
        TraceTimeline timeline = TraceTimeline.start();
        HttpExchange request = new HttpExchange();
        request.setMethod("GET");
        request.setUri("/users");
        timeline.setRequest(request);
        timeline.complete();

        storage.save(timeline);

        assertThat(storage.findByTraceId(timeline.getTraceId())).isPresent();
        assertThat(storage.search(new TraceSearchCriteria(null, "/users", null, "GET", null, null, null, null, null), 10))
                .hasSize(1);
    }
}
