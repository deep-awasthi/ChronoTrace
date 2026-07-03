package io.deep.chronotrace.core.export;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.deep.chronotrace.core.model.TraceTimeline;

public final class JsonTimelineExporter implements TimelineExporter {
    private final ObjectMapper objectMapper;

    public JsonTimelineExporter() {
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public String export(TraceTimeline timeline) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(timeline);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to export timeline as JSON", exception);
        }
    }

    @Override
    public String contentType() {
        return "application/json";
    }
}
