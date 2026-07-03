package io.deep.chronotrace.autoconfigure.http;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.TimelineEvent;
import org.springframework.boot.web.reactive.function.client.WebClientCustomizer;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

public final class ChronoTraceWebClientCustomizer implements WebClientCustomizer {
    private final TimelineRecorder recorder;
    private final ChronoTraceProperties properties;

    public ChronoTraceWebClientCustomizer(TimelineRecorder recorder, ChronoTraceProperties properties) {
        this.recorder = recorder;
        this.properties = properties;
    }

    @Override
    public void customize(WebClient.Builder webClientBuilder) {
        webClientBuilder.filter(traceFilter());
    }

    private ExchangeFilterFunction traceFilter() {
        return (request, next) -> {
            if (!properties.getCapture().isExternal()) {
                return next.exchange(request);
            }
            ClientRequest captured = ClientRequest.from(request).build();
            long started = System.nanoTime();
            return next.exchange(request)
                    .doOnNext(response -> recorder.record(TimelineEvent.builder(EventType.EXTERNAL_HTTP, "WebClient", captured.method() + " " + captured.url())
                            .durationNanos(System.nanoTime() - started)
                            .detail("status", response.statusCode().value())
                            .build()))
                    .onErrorResume(throwable -> {
                        recorder.record(TimelineEvent.builder(EventType.EXTERNAL_HTTP, "WebClient", captured.method() + " " + captured.url())
                                .durationNanos(System.nanoTime() - started)
                                .exception(throwable, throwable.toString())
                                .build());
                        return Mono.error(throwable);
                    });
        };
    }
}
