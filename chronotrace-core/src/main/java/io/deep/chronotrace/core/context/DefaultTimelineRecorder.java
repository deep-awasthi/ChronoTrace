package io.deep.chronotrace.core.context;

import io.deep.chronotrace.core.model.TimelineEvent;

public final class DefaultTimelineRecorder implements TimelineRecorder {
    @Override
    public void record(TimelineEvent event) {
        ChronoTraceContext.current().ifPresent(timeline -> timeline.addEvent(event));
    }
}
