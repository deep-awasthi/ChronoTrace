package io.deep.chronotrace.core.export;

import io.deep.chronotrace.core.model.TimelineEvent;
import io.deep.chronotrace.core.model.TraceTimeline;

import java.util.concurrent.TimeUnit;

public final class HtmlTimelineExporter implements TimelineExporter {
    @Override
    public String export(TraceTimeline timeline) {
        StringBuilder html = new StringBuilder("""
                <!doctype html><html><head><meta charset="utf-8"><title>ChronoTrace</title>
                <style>body{font-family:system-ui;margin:32px;color:#17202a}.event{border-left:4px solid #2e7d32;margin:0 0 12px;padding:8px 14px;background:#f8fafc}.ERROR{border-color:#c62828}.WARNING{border-color:#ef6c00}small{color:#5f6c7b}</style>
                </head><body>
                """);
        html.append("<h1>ChronoTrace ").append(escape(timeline.getTraceId())).append("</h1>");
        for (TimelineEvent event : timeline.orderedEvents()) {
            html.append("<section class=\"event ").append(event.getStatus()).append("\">")
                    .append("<small>").append(event.getTimestamp()).append("</small>")
                    .append("<h2>").append(escape(event.getComponent())).append(" ")
                    .append(escape(event.getOperation())).append("</h2>")
                    .append("<p>").append(TimeUnit.NANOSECONDS.toMillis(event.getDurationNanos())).append(" ms · ")
                    .append(event.getStatus()).append("</p></section>");
        }
        return html.append("</body></html>").toString();
    }

    @Override
    public String contentType() {
        return "text/html";
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
