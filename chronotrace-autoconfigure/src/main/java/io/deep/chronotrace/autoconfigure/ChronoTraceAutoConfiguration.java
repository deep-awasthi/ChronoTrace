package io.deep.chronotrace.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.deep.chronotrace.autoconfigure.aop.ChronoTraceAspect;
import io.deep.chronotrace.autoconfigure.http.ChronoTraceFilter;
import io.deep.chronotrace.autoconfigure.http.ChronoTraceRestTemplateCustomizer;
import io.deep.chronotrace.autoconfigure.http.ChronoTraceWebClientCustomizer;
import io.deep.chronotrace.autoconfigure.sql.ChronoTraceDataSourcePostProcessor;
import io.deep.chronotrace.autoconfigure.sql.ChronoTraceHibernateStatementInspector;
import io.deep.chronotrace.core.context.DefaultTimelineRecorder;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.export.HtmlTimelineExporter;
import io.deep.chronotrace.core.export.JsonTimelineExporter;
import io.deep.chronotrace.core.export.MarkdownTimelineExporter;
import io.deep.chronotrace.core.sanitizer.SensitiveDataSanitizer;
import io.deep.chronotrace.dashboard.ChronoTraceDashboardController;
import io.deep.chronotrace.storage.InMemoryTimelineStorage;
import io.deep.chronotrace.storage.JdbcTimelineStorage;
import io.deep.chronotrace.storage.RedisTimelineStorage;
import io.deep.chronotrace.storage.TimelineStorage;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;

import javax.sql.DataSource;

@AutoConfiguration
@EnableConfigurationProperties(ChronoTraceProperties.class)
@ConditionalOnProperty(prefix = "chronotrace", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ChronoTraceAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    ObjectMapper chronoTraceObjectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Bean
    @ConditionalOnMissingBean
    SensitiveDataSanitizer sensitiveDataSanitizer(ChronoTraceProperties properties) {
        return new SensitiveDataSanitizer((int) properties.getMaxBodySize().toBytes());
    }

    @Bean
    @ConditionalOnMissingBean
    TimelineRecorder timelineRecorder(ObjectProvider<MeterRegistry> meterRegistry) {
        DefaultTimelineRecorder delegate = new DefaultTimelineRecorder();
        return event -> {
            delegate.record(event);
            meterRegistry.ifAvailable(registry -> registry.timer("chronotrace.event.duration",
                    "type", event.getType().name(),
                    "status", event.getStatus().name()).record(event.getDurationNanos(), java.util.concurrent.TimeUnit.NANOSECONDS));
        };
    }

    @Bean
    @ConditionalOnMissingBean
    TimelineStorage timelineStorage(ChronoTraceProperties properties, ObjectProvider<JdbcTemplate> jdbcTemplate, ObjectProvider<StringRedisTemplate> redisTemplate) {
        return switch (properties.getStorage()) {
            case POSTGRES -> new JdbcTimelineStorage(jdbcTemplate.getIfAvailable(() -> {
                throw new IllegalStateException("chronotrace.storage=postgres requires a JdbcTemplate bean");
            }));
            case REDIS -> new RedisTimelineStorage(redisTemplate.getIfAvailable(() -> {
                throw new IllegalStateException("chronotrace.storage=redis requires a StringRedisTemplate bean");
            }));
            case INMEMORY -> new InMemoryTimelineStorage(properties.getInMemoryMaxEntries());
        };
    }

    @Bean
    @ConditionalOnMissingBean
    FilterRegistrationBean<ChronoTraceFilter> chronoTraceFilter(TimelineStorage storage,
                                                                SensitiveDataSanitizer sanitizer,
                                                                TimelineRecorder recorder,
                                                                ChronoTraceProperties properties) {
        FilterRegistrationBean<ChronoTraceFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ChronoTraceFilter(storage, sanitizer, recorder, properties));
        registration.setOrder(Integer.MIN_VALUE + 100);
        return registration;
    }

    @Bean
    @ConditionalOnMissingBean
    ChronoTraceAspect chronoTraceAspect(TimelineRecorder recorder, SensitiveDataSanitizer sanitizer, ChronoTraceProperties properties) {
        return new ChronoTraceAspect(recorder, sanitizer, properties);
    }

    @Bean
    @ConditionalOnClass(RestTemplate.class)
    RestTemplateCustomizer chronoTraceRestTemplateCustomizer(TimelineRecorder recorder,
                                                            SensitiveDataSanitizer sanitizer,
                                                            ChronoTraceProperties properties) {
        return new ChronoTraceRestTemplateCustomizer(recorder, sanitizer, properties);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(WebClient.class)
    static class WebClientConfiguration {
        @Bean
        org.springframework.boot.web.reactive.function.client.WebClientCustomizer chronoTraceWebClientCustomizer(TimelineRecorder recorder,
                                                                                                                ChronoTraceProperties properties) {
            return new ChronoTraceWebClientCustomizer(recorder, properties);
        }
    }

    @Bean
    @ConditionalOnBean(DataSource.class)
    ChronoTraceDataSourcePostProcessor chronoTraceDataSourcePostProcessor(TimelineRecorder recorder, ChronoTraceProperties properties) {
        return new ChronoTraceDataSourcePostProcessor(recorder, properties);
    }

    @Bean
    @ConditionalOnClass(name = "org.hibernate.resource.jdbc.spi.StatementInspector")
    HibernatePropertiesCustomizer chronoTraceHibernatePropertiesCustomizer(TimelineRecorder recorder, ChronoTraceProperties properties) {
        return hibernateProperties -> hibernateProperties.put("hibernate.session_factory.statement_inspector",
                new ChronoTraceHibernateStatementInspector(recorder, properties));
    }

    @Bean
    @ConditionalOnMissingBean
    ChronoTraceDashboardController chronoTraceDashboardController(TimelineStorage storage, ObjectMapper objectMapper) {
        return new ChronoTraceDashboardController(storage, new JsonTimelineExporter(), new HtmlTimelineExporter(), new MarkdownTimelineExporter(), objectMapper);
    }
}
