package io.deep.chronotrace.autoconfigure.http;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.context.ChronoTraceContext;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.HttpExchange;
import io.deep.chronotrace.core.model.TimelineEvent;
import io.deep.chronotrace.core.model.TraceTimeline;
import io.deep.chronotrace.core.sanitizer.SensitiveDataSanitizer;
import io.deep.chronotrace.storage.TimelineStorage;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.security.Principal;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ChronoTraceFilter extends OncePerRequestFilter {
    private final TimelineStorage storage;
    private final SensitiveDataSanitizer sanitizer;
    private final TimelineRecorder recorder;
    private final ChronoTraceProperties properties;

    public ChronoTraceFilter(TimelineStorage storage,
                             SensitiveDataSanitizer sanitizer,
                             TimelineRecorder recorder,
                             ChronoTraceProperties properties) {
        this.storage = storage;
        this.sanitizer = sanitizer;
        this.recorder = recorder;
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/chronotrace");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        TraceTimeline timeline = TraceTimeline.start();
        CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request, (int) properties.getMaxBodySize().toBytes());
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        ChronoTraceContext.start(timeline);
        long started = System.nanoTime();
        try {
            timeline.setRequest(buildRequest(wrappedRequest));
            recorder.record(TimelineEvent.builder(EventType.REQUEST, "Servlet Filter", request.getMethod() + " " + request.getRequestURI())
                    .detail("ipAddress", request.getRemoteAddr())
                    .detail("thread", Thread.currentThread().getName())
                    .build());
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } catch (Throwable throwable) {
            recorder.record(TimelineEvent.builder(EventType.EXCEPTION, "Servlet Filter", throwable.getClass().getSimpleName())
                    .exception(throwable, stackTrace(throwable))
                    .build());
            throw throwable;
        } finally {
            long duration = System.nanoTime() - started;
            HttpExchange responseExchange = new HttpExchange();
            responseExchange.setStatus(wrappedResponse.getStatus());
            if (properties.getCapture().isResponse()) {
                responseExchange.setBody(sanitizer.sanitizeText(wrappedResponse.bodyAsString((int) properties.getMaxBodySize().toBytes())));
            }
            timeline.setResponse(responseExchange);
            recorder.record(TimelineEvent.builder(EventType.RESPONSE, "Servlet Filter", "Response sent")
                    .durationNanos(duration)
                    .detail("status", wrappedResponse.getStatus())
                    .build());
            timeline.complete();
            storage.save(timeline);
            response.setHeader("X-ChronoTrace-Id", timeline.getTraceId());
            ChronoTraceContext.clear();
        }
    }

    private HttpExchange buildRequest(CachedBodyHttpServletRequest request) {
        HttpExchange exchange = new HttpExchange();
        exchange.setMethod(request.getMethod());
        exchange.setUri(request.getRequestURI());
        exchange.setIpAddress(request.getRemoteAddr());
        exchange.setSessionId(request.getRequestedSessionId());
        Principal principal = request.getUserPrincipal();
        exchange.setUser(principal == null ? null : principal.getName());
        if (properties.getCapture().isHeaders()) {
            exchange.setHeaders(sanitizer.sanitizeHeaders(headers(request)));
        }
        exchange.setQueryParameters(queryParameters(request));
        Object pathVariables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables instanceof Map<?, ?> map) {
            Map<String, String> variables = new LinkedHashMap<>();
            map.forEach((key, value) -> variables.put(String.valueOf(key), String.valueOf(value)));
            exchange.setPathVariables(variables);
        }
        if (properties.getCapture().isRequest()) {
            exchange.setBody(sanitizer.sanitizeText(request.bodyAsString()));
        }
        return exchange;
    }

    private Map<String, String> headers(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            headers.put(name, request.getHeader(name));
        }
        return headers;
    }

    private Map<String, String> queryParameters(HttpServletRequest request) {
        Map<String, String> parameters = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> parameters.put(key, String.join(",", values)));
        return Collections.unmodifiableMap(parameters);
    }

    private String stackTrace(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }
}
