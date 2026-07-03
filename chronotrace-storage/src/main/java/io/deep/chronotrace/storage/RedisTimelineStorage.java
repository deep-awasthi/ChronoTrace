package io.deep.chronotrace.storage;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class RedisTimelineStorage implements TimelineStorage {
    private static final String KEY_PREFIX = "chronotrace:timeline:";
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisTimelineStorage(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public void save(TraceTimeline timeline) {
        redisTemplate.opsForValue().set(KEY_PREFIX + timeline.getTraceId(), write(timeline.snapshot()));
    }

    @Override
    public Optional<TraceTimeline> findByTraceId(String traceId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(KEY_PREFIX + traceId)).map(this::read);
    }

    @Override
    public List<TraceTimeline> search(TraceSearchCriteria criteria, int limit) {
        Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
        if (keys == null) {
            return List.of();
        }
        InMemoryTimelineStorage matcher = new InMemoryTimelineStorage(Math.max(keys.size(), 1));
        keys.stream()
                .map(key -> redisTemplate.opsForValue().get(key))
                .filter(value -> value != null)
                .map(this::read)
                .forEach(matcher::save);
        return matcher.search(criteria, limit).stream()
                .sorted(Comparator.comparing(TraceTimeline::getStartedAt).reversed())
                .limit(limit)
                .toList();
    }

    private String write(TraceTimeline timeline) {
        try {
            return objectMapper.writeValueAsString(timeline);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize timeline", exception);
        }
    }

    private TraceTimeline read(String payload) {
        try {
            return objectMapper.readValue(payload, TraceTimeline.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize timeline", exception);
        }
    }
}
