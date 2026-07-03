package io.deep.chronotrace.core.export;

import io.deep.chronotrace.core.model.TraceTimeline;

public interface TimelineExporter {
    String export(TraceTimeline timeline);

    String contentType();
}
