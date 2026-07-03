package io.deep.chronotrace.core.model;

import java.time.Instant;

public record TraceSearchCriteria(
        String traceId,
        String uri,
        String user,
        String method,
        Instant from,
        Instant to,
        Integer statusCode,
        Boolean exception,
        Long minDurationMillis
) {
}
