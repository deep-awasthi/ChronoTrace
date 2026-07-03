package io.deep.chronotrace.autoconfigure.aop;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.annotation.ChronoIgnore;
import io.deep.chronotrace.core.annotation.ChronoSensitive;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.TimelineEvent;
import io.deep.chronotrace.core.sanitizer.SensitiveDataSanitizer;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

@Aspect
public final class ChronoTraceAspect {
    private final TimelineRecorder recorder;
    private final SensitiveDataSanitizer sanitizer;
    private final ChronoTraceProperties properties;

    public ChronoTraceAspect(TimelineRecorder recorder, SensitiveDataSanitizer sanitizer, ChronoTraceProperties properties) {
        this.recorder = recorder;
        this.sanitizer = sanitizer;
        this.properties = properties;
    }

    @Around("(within(@org.springframework.web.bind.annotation.RestController *) || within(@org.springframework.stereotype.Controller *)) && !@within(io.deep.chronotrace.core.annotation.ChronoIgnore)")
    public Object traceController(ProceedingJoinPoint joinPoint) throws Throwable {
        return trace(joinPoint, EventType.CONTROLLER, properties.getCapture().isRequest());
    }

    @Around("within(@org.springframework.stereotype.Service *) && !@within(io.deep.chronotrace.core.annotation.ChronoIgnore)")
    public Object traceService(ProceedingJoinPoint joinPoint) throws Throwable {
        return trace(joinPoint, EventType.SERVICE, properties.getCapture().isServices());
    }

    @Around("(within(@org.springframework.stereotype.Repository *) || this(org.springframework.data.repository.Repository)) && !@within(io.deep.chronotrace.core.annotation.ChronoIgnore)")
    public Object traceRepository(ProceedingJoinPoint joinPoint) throws Throwable {
        return trace(joinPoint, EventType.REPOSITORY, properties.getCapture().isRepositories());
    }

    private Object trace(ProceedingJoinPoint joinPoint, EventType type, boolean enabled) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Class<?> targetClass = joinPoint.getTarget() == null ? signature.getDeclaringType() : joinPoint.getTarget().getClass();
        if (!enabled || isIgnored(method, targetClass)) {
            return joinPoint.proceed();
        }
        long started = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            recorder.record(baseEvent(type, targetClass, method, signature, joinPoint.getArgs())
                    .durationNanos(System.nanoTime() - started)
                    .detail("returnValue", sanitizer.sanitizeObject(result))
                    .build());
            return result;
        } catch (Throwable throwable) {
            recorder.record(baseEvent(type, targetClass, method, signature, joinPoint.getArgs())
                    .durationNanos(System.nanoTime() - started)
                    .exception(throwable, stackTrace(throwable))
                    .build());
            throw throwable;
        }
    }

    private TimelineEvent.Builder baseEvent(EventType type, Class<?> targetClass, Method method, MethodSignature signature, Object[] args) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        String[] parameterNames = signature.getParameterNames();
        Annotation[][] annotations = method.getParameterAnnotations();
        for (int index = 0; index < args.length; index++) {
            String name = parameterNames == null || parameterNames.length <= index ? "arg" + index : parameterNames[index];
            arguments.put(name, hasSensitiveAnnotation(annotations[index]) ? SensitiveDataSanitizer.MASK : sanitizer.sanitizeObject(args[index]));
        }
        return TimelineEvent.builder(type, componentName(type, targetClass), method.getName())
                .detail("arguments", arguments)
                .detail("thread", Thread.currentThread().getName());
    }

    private String componentName(EventType type, Class<?> targetClass) {
        if (targetClass.isAnnotationPresent(RestController.class) || targetClass.isAnnotationPresent(Controller.class)) {
            return targetClass.getSimpleName();
        }
        if (targetClass.isAnnotationPresent(Service.class)) {
            return targetClass.getSimpleName();
        }
        if (targetClass.isAnnotationPresent(Repository.class) || type == EventType.REPOSITORY) {
            return targetClass.getSimpleName();
        }
        return targetClass.getName();
    }

    private boolean isIgnored(Method method, Class<?> targetClass) {
        return method.isAnnotationPresent(ChronoIgnore.class) || targetClass.isAnnotationPresent(ChronoIgnore.class);
    }

    private boolean hasSensitiveAnnotation(Annotation[] annotations) {
        for (Annotation annotation : annotations) {
            if (annotation.annotationType().equals(ChronoSensitive.class)) {
                return true;
            }
        }
        return false;
    }

    private String stackTrace(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }
}
