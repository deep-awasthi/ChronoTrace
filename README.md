# ChronoTrace

ChronoTrace is a Spring Boot request time machine. It records the execution timeline of each HTTP request inside a Spring Boot application and exposes replay, search, export, and dashboard views after the request completes.

It is not a logging framework, APM, or distributed tracing system. It is a zero-code-change request recorder for controllers, services, repositories, SQL, external HTTP calls, responses, exceptions, and request metadata.

## Prerequisites

1. Install Java 21 or newer.
2. Install Maven 3.9 or newer.
3. Install Docker if you want to run PostgreSQL or Redis storage locally.
4. Make sure port `8080` is free, or use another port in the run command.

Check your local tools:

```bash
java -version
mvn -version
docker --version
```

## Step 1: Build The Project

From the repository root:

```bash
mvn clean test
```

This compiles all modules and runs the unit and auto-configuration tests.

Install the local artifacts into your Maven repository when you want to run only the demo module or try the starter from another local project:

```bash
mvn install -DskipTests
```

## Step 2: Add ChronoTrace To A Spring Boot App

```xml
<dependency>
  <groupId>io.deep</groupId>
  <artifactId>chronotrace-spring-boot-starter</artifactId>
  <version>1.0.0</version>
</dependency>
```

```java
@EnableChronoTrace
@SpringBootApplication
class Application {
}
```

That is the whole application-side setup. ChronoTrace beans are auto-configured by the starter.

## Step 3: Configure ChronoTrace

Use the defaults for an in-memory local setup:

```yaml
chronotrace:
  enabled: true
  storage: inmemory
  max-body-size: 5MB
  capture:
    request: true
    response: true
    headers: true
    security: true
    services: true
    repositories: true
    sql: true
    external: true
```

Storage values:

- `inmemory`: default bounded local store.
- `postgres`: JDBC-backed persistence. Requires a `JdbcTemplate`.
- `redis`: Redis-backed persistence. Requires a `StringRedisTemplate`.

## Features

- Request and response capture with trace id, method, URI, headers, query parameters, body, status, session, user, IP address, and thread.
- Spring AOP interception for controllers, services, and repositories.
- JDBC SQL timing with bind parameters.
- RestTemplate and WebClient outbound HTTP timing.
- Exception timeline events with stack traces.
- Sensitive data masking for passwords, authorization, cookies, JWTs, API keys, secrets, and tokens.
- Embedded dashboard at `/chronotrace`.
- Replay API at `/chronotrace/replay/{traceId}`.
- Timeline API at `/chronotrace/timeline/{traceId}`.
- Search API at `/chronotrace/search`.
- Export API at `/chronotrace/export/{traceId}?format=json|html|markdown`.
- In-memory, PostgreSQL/JDBC, and Redis storage strategies.
- Micrometer timer metrics for recorded event durations.

## Step 4: Run The Demo

Default port:

```bash
mvn spring-boot:run -pl chronotrace-demo
```

Alternate port if `8080` is already in use:

```bash
mvn spring-boot:run -pl chronotrace-demo -Dspring-boot.run.arguments=--server.port=8081
```

Open the demo:

- Dashboard: `http://localhost:8080/chronotrace`
- H2 console: `http://localhost:8080/h2-console`
- Alternate-port dashboard: `http://localhost:8081/chronotrace`

## Step 5: Generate Demo Traces

Create a login trace:

```bash
curl -i -X POST http://localhost:8080/api/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ada@example.com","password":"password"}'
```

The response includes a trace id header:

```text
X-ChronoTrace-Id: <trace-id>
```

Exercise authenticated endpoints:

```bash
curl -u demo:demo http://localhost:8080/api/users
curl -u demo:demo http://localhost:8080/api/products
curl -u demo:demo -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"userId":1,"productId":1,"quantity":2}'
curl -u demo:demo http://localhost:8080/api/orders/user/1
```

Generate an exception trace:

```bash
curl -u demo:demo http://localhost:8080/api/boom
```

Generate an external HTTP trace:

```bash
curl http://localhost:8080/api/external/ping
```

If you started the demo on `8081`, replace `8080` with `8081` in the commands above.

## Step 6: Inspect Traces

Use the dashboard:

```text
http://localhost:8080/chronotrace
```

Search recent traces:

```bash
curl 'http://localhost:8080/chronotrace/search?limit=20'
```

Search by URI, method, status, or failure:

```bash
curl 'http://localhost:8080/chronotrace/search?uri=/api/login&method=POST&limit=10'
curl 'http://localhost:8080/chronotrace/search?statusCode=500&exception=true'
```

Replay one complete request:

```bash
curl 'http://localhost:8080/chronotrace/replay/<trace-id>'
```

Fetch only timeline events:

```bash
curl 'http://localhost:8080/chronotrace/timeline/<trace-id>'
```

View aggregate stats:

```bash
curl 'http://localhost:8080/chronotrace/stats'
```

## Step 7: Export Timelines

Export JSON:

```bash
curl -o trace.json 'http://localhost:8080/chronotrace/export/<trace-id>?format=json'
```

Export HTML:

```bash
curl -o trace.html 'http://localhost:8080/chronotrace/export/<trace-id>?format=html'
```

Export Markdown:

```bash
curl -o trace.md 'http://localhost:8080/chronotrace/export/<trace-id>?format=markdown'
```

## Step 8: Run Storage Infrastructure

Start PostgreSQL and Redis:

```bash
docker compose up -d postgres redis
```

Stop them:

```bash
docker compose down
```

Check container health:

```bash
docker compose ps
```

## Step 9: Use PostgreSQL Storage

Set these properties:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/chronotrace
    username: chronotrace
    password: chronotrace
chronotrace:
  storage: postgres
```

Run the demo with PostgreSQL available:

```bash
docker compose up -d postgres
mvn spring-boot:run -pl chronotrace-demo
```

ChronoTrace creates its `chronotrace_timeline` table automatically.

## Step 10: Use Redis Storage

Set:

```yaml
chronotrace:
  storage: redis
spring:
  data:
    redis:
      host: localhost
      port: 6379
```

Run Redis and the demo:

```bash
docker compose up -d redis
mvn spring-boot:run -pl chronotrace-demo
```

## Step 11: Verify Sensitive Data Masking

ChronoTrace masks sensitive values in method arguments, return values, headers, request bodies, and response bodies.

Names containing these terms are masked:

- `password`
- `authorization`
- `cookie`
- `jwt`
- `token`
- `api-key`
- `secret`

You can also mark fields, parameters, or methods with:

```java
@ChronoSensitive
```

Skip recording for a class or method:

```java
@ChronoIgnore
```

## Step 12: Run A Quick Smoke Test

Start the demo on port `8081`:

```bash
mvn spring-boot:run -pl chronotrace-demo -Dspring-boot.run.arguments=--server.port=8081
```

In another terminal:

```bash
curl -s -i -X POST http://localhost:8081/api/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ada@example.com","password":"password"}'

curl -s 'http://localhost:8081/chronotrace/search?limit=5'
```

Expected result:

- The login response contains `X-ChronoTrace-Id`.
- The trace contains `REQUEST`, `CONTROLLER`, `SERVICE`, `REPOSITORY`, `SQL`, and `RESPONSE` events.
- `password` and `token` values are returned as `***MASKED***`.

## Step 13: Package Artifacts

Build jars:

```bash
mvn clean package
```

Install locally:

```bash
mvn clean install
```

The starter artifact is:

```text
chronotrace-starter/target/chronotrace-spring-boot-starter-1.0.0.jar
```

## Step 14: Troubleshooting

Port already in use:

```bash
mvn spring-boot:run -pl chronotrace-demo -Dspring-boot.run.arguments=--server.port=8081
```

Sibling module dependency cannot be resolved when running only the demo:

```bash
mvn install -DskipTests
mvn spring-boot:run -pl chronotrace-demo
```

No traces appear:

- Confirm `chronotrace.enabled=true`.
- Make a request to an application endpoint, not `/chronotrace`.
- Check that the application includes `@EnableChronoTrace`.
- Check that storage is reachable when using `postgres` or `redis`.

Dashboard endpoints fail with security:

- Permit `/chronotrace/**` in your app security configuration, or require your preferred admin role.

## Architecture

ChronoTrace is split into focused Maven modules:

- `chronotrace-core`: domain model, annotations, context, masking, exporters.
- `chronotrace-storage`: storage strategy interface and in-memory/JDBC/Redis providers.
- `chronotrace-dashboard`: replay/search/export APIs and plain HTML dashboard.
- `chronotrace-autoconfigure`: Spring Boot auto-configuration, servlet filter, AOP, SQL, and HTTP instrumentation.
- `chronotrace-spring-boot-starter`: one-dependency starter.
- `chronotrace-demo`: H2 demo app with login, CRUD, orders, outbound REST, and exception examples.

## Extension Guide

New timeline producers should depend only on `TimelineRecorder` and emit `TimelineEvent` objects. New storage providers should implement `TimelineStorage` and be selected from auto-configuration. Future instrumentation for Kafka, RabbitMQ, GraphQL, gRPC, WebSocket, Spring Batch, Quartz, and OpenTelemetry can use the same event model and context propagation.
