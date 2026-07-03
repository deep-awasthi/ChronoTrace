package io.deep.chronotrace.autoconfigure.http;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.TimelineEvent;
import io.deep.chronotrace.core.sanitizer.SensitiveDataSanitizer;
import org.springframework.boot.web.client.RestTemplateCustomizer;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ChronoTraceRestTemplateCustomizer implements RestTemplateCustomizer {
    private final TimelineRecorder recorder;
    private final SensitiveDataSanitizer sanitizer;
    private final ChronoTraceProperties properties;

    public ChronoTraceRestTemplateCustomizer(TimelineRecorder recorder,
                                             SensitiveDataSanitizer sanitizer,
                                             ChronoTraceProperties properties) {
        this.recorder = recorder;
        this.sanitizer = sanitizer;
        this.properties = properties;
    }

    @Override
    public void customize(RestTemplate restTemplate) {
        restTemplate.getInterceptors().add(new Interceptor());
    }

    private final class Interceptor implements ClientHttpRequestInterceptor {
        @Override
        public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
            if (!properties.getCapture().isExternal()) {
                return execution.execute(request, body);
            }
            long started = System.nanoTime();
            try {
                ClientHttpResponse response = execution.execute(request, body);
                recorder.record(TimelineEvent.builder(EventType.EXTERNAL_HTTP, "RestTemplate", request.getMethod() + " " + request.getURI())
                        .durationNanos(System.nanoTime() - started)
                        .detail("headers", sanitizer.sanitizeHeaders(headers(request)))
                        .detail("requestBody", sanitizer.sanitizeText(new String(body)))
                        .detail("status", response.getStatusCode().value())
                        .build());
                return response;
            } catch (IOException exception) {
                recorder.record(TimelineEvent.builder(EventType.EXTERNAL_HTTP, "RestTemplate", request.getMethod() + " " + request.getURI())
                        .durationNanos(System.nanoTime() - started)
                        .exception(exception, exception.toString())
                        .build());
                throw exception;
            }
        }

        private Map<String, String> headers(HttpRequest request) {
            Map<String, String> headers = new LinkedHashMap<>();
            request.getHeaders().forEach((key, values) -> headers.put(key, String.join(",", values)));
            return headers;
        }
    }
}
