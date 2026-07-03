package io.deep.chronotrace.core.context;

import io.deep.chronotrace.core.model.TimelineEvent;

public interface TimelineRecorder {
    void record(TimelineEvent event);
}
