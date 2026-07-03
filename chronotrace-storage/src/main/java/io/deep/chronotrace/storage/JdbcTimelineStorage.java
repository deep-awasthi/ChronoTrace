package io.deep.chronotrace.storage;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcTimelineStorage implements TimelineStorage {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcTimelineStorage(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.jdbcTemplate.execute("""
                create table if not exists chronotrace_timeline (
                    trace_id varchar(80) primary key,
                    started_at timestamp not null,
                    method varchar(16),
                    uri varchar(2048),
                    username varchar(256),
                    status_code integer,
                    failed boolean not null,
                    payload text not null
                )
                """);
    }

    @Override
    public void save(TraceTimeline timeline) {
        int updated = jdbcTemplate.update("""
                        update chronotrace_timeline
                        set started_at = ?, method = ?, uri = ?, username = ?, status_code = ?, failed = ?, payload = ?
                        where trace_id = ?
                        """,
                java.sql.Timestamp.from(timeline.getStartedAt()),
                timeline.getRequest() == null ? null : timeline.getRequest().getMethod(),
                timeline.getRequest() == null ? null : timeline.getRequest().getUri(),
                timeline.getRequest() == null ? null : timeline.getRequest().getUser(),
                timeline.getResponse() == null ? null : timeline.getResponse().getStatus(),
                timeline.getStatus().name().equals("ERROR"),
                write(timeline.snapshot()),
                timeline.getTraceId());
        if (updated > 0) {
            return;
        }
        jdbcTemplate.update("""
                        insert into chronotrace_timeline
                        (trace_id, started_at, method, uri, username, status_code, failed, payload)
                        values (?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                timeline.getTraceId(),
                java.sql.Timestamp.from(timeline.getStartedAt()),
                timeline.getRequest() == null ? null : timeline.getRequest().getMethod(),
                timeline.getRequest() == null ? null : timeline.getRequest().getUri(),
                timeline.getRequest() == null ? null : timeline.getRequest().getUser(),
                timeline.getResponse() == null ? null : timeline.getResponse().getStatus(),
                timeline.getStatus().name().equals("ERROR"),
                write(timeline.snapshot()));
    }

    @Override
    public Optional<TraceTimeline> findByTraceId(String traceId) {
        return jdbcTemplate.query("select payload from chronotrace_timeline where trace_id = ?",
                        (rs, rowNum) -> read(rs), traceId)
                .stream()
                .findFirst();
    }

    @Override
    public List<TraceTimeline> search(TraceSearchCriteria criteria, int limit) {
        StringBuilder sql = new StringBuilder("select payload from chronotrace_timeline where 1=1");
        new CriteriaAppender(criteria).appendTo(sql);
        sql.append(" order by started_at desc limit ").append(Math.max(1, limit));
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> read(rs));
    }

    private String write(TraceTimeline timeline) {
        try {
            return objectMapper.writeValueAsString(timeline);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize timeline", exception);
        }
    }

    private TraceTimeline read(ResultSet resultSet) throws SQLException {
        try {
            return objectMapper.readValue(resultSet.getString("payload"), TraceTimeline.class);
        } catch (JsonProcessingException exception) {
            throw new SQLException("Unable to deserialize timeline", exception);
        }
    }

    private static final class CriteriaAppender {
        private final TraceSearchCriteria criteria;

        private CriteriaAppender(TraceSearchCriteria criteria) {
            this.criteria = criteria;
        }

        private void appendTo(StringBuilder sql) {
            if (criteria == null) {
                return;
            }
            if (criteria.traceId() != null) {
                sql.append(" and trace_id like '%").append(escape(criteria.traceId())).append("%'");
            }
            if (criteria.uri() != null) {
                sql.append(" and uri like '%").append(escape(criteria.uri())).append("%'");
            }
            if (criteria.user() != null) {
                sql.append(" and username = '").append(escape(criteria.user())).append("'");
            }
            if (criteria.method() != null) {
                sql.append(" and method = '").append(escape(criteria.method().toUpperCase())).append("'");
            }
            if (criteria.statusCode() != null) {
                sql.append(" and status_code = ").append(criteria.statusCode());
            }
            if (criteria.exception() != null) {
                sql.append(" and failed = ").append(criteria.exception());
            }
        }

        private String escape(String value) {
            return value.replace("'", "''");
        }
    }
}
