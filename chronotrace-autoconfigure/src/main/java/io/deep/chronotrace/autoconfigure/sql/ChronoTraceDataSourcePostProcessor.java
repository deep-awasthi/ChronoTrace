package io.deep.chronotrace.autoconfigure.sql;

import io.deep.chronotrace.autoconfigure.ChronoTraceProperties;
import io.deep.chronotrace.core.context.TimelineRecorder;
import io.deep.chronotrace.core.model.EventType;
import io.deep.chronotrace.core.model.TimelineEvent;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ChronoTraceDataSourcePostProcessor implements BeanPostProcessor {
    private final TimelineRecorder recorder;
    private final ChronoTraceProperties properties;

    public ChronoTraceDataSourcePostProcessor(TimelineRecorder recorder, ChronoTraceProperties properties) {
        this.recorder = recorder;
        this.properties = properties;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSource dataSource && properties.getCapture().isSql() && !Proxy.isProxyClass(bean.getClass())) {
            return Proxy.newProxyInstance(dataSource.getClass().getClassLoader(), new Class<?>[]{DataSource.class}, new DataSourceHandler(dataSource));
        }
        return bean;
    }

    private final class DataSourceHandler implements InvocationHandler {
        private final DataSource delegate;

        private DataSourceHandler(DataSource delegate) {
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Object result = method.invoke(delegate, args);
            if (result instanceof Connection connection && method.getName().startsWith("getConnection")) {
                return Proxy.newProxyInstance(connection.getClass().getClassLoader(), new Class<?>[]{Connection.class}, new ConnectionHandler(connection));
            }
            return result;
        }
    }

    private final class ConnectionHandler implements InvocationHandler {
        private final Connection delegate;

        private ConnectionHandler(Connection delegate) {
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Object result = method.invoke(delegate, args);
            if (result instanceof PreparedStatement statement && args != null && args.length > 0 && args[0] instanceof String sql) {
                return Proxy.newProxyInstance(statement.getClass().getClassLoader(), new Class<?>[]{PreparedStatement.class}, new PreparedStatementHandler(statement, sql));
            }
            if (result instanceof Statement statement && method.getName().equals("createStatement")) {
                return Proxy.newProxyInstance(statement.getClass().getClassLoader(), new Class<?>[]{Statement.class}, new StatementHandler(statement));
            }
            return result;
        }
    }

    private final class PreparedStatementHandler implements InvocationHandler {
        private final PreparedStatement delegate;
        private final String sql;
        private final Map<Integer, Object> bindParameters = new LinkedHashMap<>();

        private PreparedStatementHandler(PreparedStatement delegate, String sql) {
            this.delegate = delegate;
            this.sql = sql;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().startsWith("set") && args != null && args.length >= 2 && args[0] instanceof Integer index) {
                bindParameters.put(index, args[1]);
            }
            if (method.getName().startsWith("execute")) {
                return executeWithTrace(method, args, sql, bindParameters);
            }
            return method.invoke(delegate, args);
        }

        private Object executeWithTrace(Method method, Object[] args, String statementSql, Map<Integer, Object> parameters) throws Throwable {
            long started = System.nanoTime();
            try {
                Object result = method.invoke(delegate, args);
                recorder.record(TimelineEvent.builder(EventType.SQL, "JDBC", operationName(method, statementSql))
                        .durationNanos(System.nanoTime() - started)
                        .detail("sql", statementSql)
                        .detail("bindParameters", parameters)
                        .detail("returnedRows", returnedRows(result))
                        .build());
                return result;
            } catch (Throwable throwable) {
                recorder.record(TimelineEvent.builder(EventType.SQL, "JDBC", operationName(method, statementSql))
                        .durationNanos(System.nanoTime() - started)
                        .detail("sql", statementSql)
                        .detail("bindParameters", parameters)
                        .exception(throwable, stackTrace(throwable))
                        .build());
                throw throwable;
            }
        }
    }

    private final class StatementHandler implements InvocationHandler {
        private final Statement delegate;

        private StatementHandler(Statement delegate) {
            this.delegate = delegate;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().startsWith("execute") && args != null && args.length > 0 && args[0] instanceof String sql) {
                long started = System.nanoTime();
                try {
                    Object result = method.invoke(delegate, args);
                    recorder.record(TimelineEvent.builder(EventType.SQL, "JDBC", operationName(method, sql))
                            .durationNanos(System.nanoTime() - started)
                            .detail("sql", sql)
                            .detail("returnedRows", returnedRows(result))
                            .build());
                    return result;
                } catch (Throwable throwable) {
                    recorder.record(TimelineEvent.builder(EventType.SQL, "JDBC", operationName(method, sql))
                            .durationNanos(System.nanoTime() - started)
                            .detail("sql", sql)
                            .exception(throwable, stackTrace(throwable))
                            .build());
                    throw throwable;
                }
            }
            return method.invoke(delegate, args);
        }
    }

    private String operationName(Method method, String sql) {
        String compact = sql == null ? "" : sql.strip().replaceAll("\\s+", " ");
        String preview = compact.length() > 96 ? compact.substring(0, 96) + "..." : compact;
        return method.getName() + " " + preview;
    }

    private Object returnedRows(Object result) {
        if (result instanceof Number number) {
            return number;
        }
        if (result instanceof Boolean) {
            return "unknown";
        }
        return result == null ? 0 : "result-set";
    }

    private String stackTrace(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }
}
