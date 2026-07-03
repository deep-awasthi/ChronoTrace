package io.deep.chronotrace.autoconfigure.sql;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.TimelineEvent;
import org.hibernate.resource.jdbc.spi.StatementInspector;

public final class ChronoTraceHibernateStatementInspector implements StatementInspector {
    private final TimelineRecorder recorder;
    private final ChronoTraceProperties properties;

    public ChronoTraceHibernateStatementInspector(TimelineRecorder recorder, ChronoTraceProperties properties) {
        this.recorder = recorder;
        this.properties = properties;
    }

    @Override
    public String inspect(String sql) {
        if (properties.getCapture().isSql()) {
            recorder.record(TimelineEvent.builder(EventType.SQL, "Hibernate", preview(sql))
                    .detail("sql", sql)
                    .detail("bindParameters", "managed by JDBC driver")
                    .detail("returnedRows", "unknown")
                    .build());
        }
        return sql;
    }

    private String preview(String sql) {
        String compact = sql == null ? "" : sql.strip().replaceAll("\\s+", " ");
        return compact.length() > 96 ? compact.substring(0, 96) + "..." : compact;
    }
}
