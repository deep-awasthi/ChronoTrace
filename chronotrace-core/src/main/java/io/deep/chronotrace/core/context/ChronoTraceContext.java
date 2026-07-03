package io.deep.chronotrace.core.context;

import io.deep.chronotrace.core.model.TraceTimeline;

import java.util.Optional;

public final class ChronoTraceContext {
    private static final ThreadLocal<TraceTimeline> CURRENT = new InheritableThreadLocal<>();

    private ChronoTraceContext() {
    }

    public static void start(TraceTimeline timeline) {
        CURRENT.set(timeline);
    }

    public static Optional<TraceTimeline> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static String traceId() {
        return current().map(TraceTimeline::getTraceId).orElse(null);
    }

    public static void clear() {
        CURRENT.remove();
    }
}
