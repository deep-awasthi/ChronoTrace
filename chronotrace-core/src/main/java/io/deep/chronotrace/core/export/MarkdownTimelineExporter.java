package io.deep.chronotrace.core.export;

import io.deep.chronotrace.core.model.TimelineEvent;
import io.deep.chronotrace.core.model.TraceTimeline;

import java.util.concurrent.TimeUnit;

public final class MarkdownTimelineExporter implements TimelineExporter {
    @Override
    public String export(TraceTimeline timeline) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("# ChronoTrace ").append(timeline.getTraceId()).append("\n\n");
        if (timeline.getRequest() != null) {
            markdown.append("`").append(timeline.getRequest().getMethod()).append(" ")
                    .append(timeline.getRequest().getUri()).append("`\n\n");
        }
        markdown.append("| Time | Component | Operation | Duration | Status |\n");
        markdown.append("| --- | --- | --- | ---: | --- |\n");
        for (TimelineEvent event : timeline.orderedEvents()) {
            markdown.append("| ")
                    .append(event.getTimestamp()).append(" | ")
                    .append(event.getComponent()).append(" | ")
                    .append(event.getOperation()).append(" | ")
                    .append(TimeUnit.NANOSECONDS.toMillis(event.getDurationNanos())).append(" ms | ")
                    .append(event.getStatus()).append(" |\n");
        }
        return markdown.toString();
    }

    @Override
    public String contentType() {
        return "text/markdown";
    }
}
