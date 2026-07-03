package io.deep.chronotrace.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.deep.chronotrace.core.annotation.ChronoIgnore;
import io.deep.chronotrace.core.export.HtmlTimelineExporter;
import io.deep.chronotrace.core.export.JsonTimelineExporter;
import io.deep.chronotrace.core.export.MarkdownTimelineExporter;
import io.deep.chronotrace.core.export.TimelineExporter;
import io.deep.chronotrace.core.model.TraceSearchCriteria;
import io.deep.chronotrace.core.model.TraceTimeline;
import io.deep.chronotrace.storage.TimelineStorage;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/chronotrace")
@ChronoIgnore
public final class ChronoTraceDashboardController {
    private final TimelineStorage storage;
    private final JsonTimelineExporter jsonExporter;
    private final HtmlTimelineExporter htmlExporter;
    private final MarkdownTimelineExporter markdownExporter;
    private final ObjectMapper objectMapper;

    public ChronoTraceDashboardController(TimelineStorage storage,
                                          JsonTimelineExporter jsonExporter,
                                          HtmlTimelineExporter htmlExporter,
                                          MarkdownTimelineExporter markdownExporter,
                                          ObjectMapper objectMapper) {
        this.storage = storage;
        this.jsonExporter = jsonExporter;
        this.htmlExporter = htmlExporter;
        this.markdownExporter = markdownExporter;
        this.objectMapper = objectMapper;
    }

    @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard() {
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>ChronoTrace</title>
                  <style>
                    :root{color-scheme:light;--ink:#1f2937;--muted:#667085;--line:#d7dee8;--ok:#238636;--warn:#b95c00;--bad:#c62828;--bg:#f6f8fb;--panel:#fff}
                    *{box-sizing:border-box}body{margin:0;font-family:Inter,ui-sans-serif,system-ui,Segoe UI,sans-serif;background:var(--bg);color:var(--ink)}
                    header{padding:22px 28px;border-bottom:1px solid var(--line);background:#fff;display:flex;align-items:center;justify-content:space-between;gap:18px}
                    h1{font-size:24px;margin:0}main{display:grid;grid-template-columns:minmax(320px,420px) 1fr;gap:0;min-height:calc(100vh - 73px)}
                    aside{border-right:1px solid var(--line);background:#fff;padding:18px;overflow:auto}.viewer{padding:22px 28px;overflow:auto}
                    form{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:14px}input,select,button{height:36px;border:1px solid var(--line);border-radius:6px;padding:0 10px;background:#fff;color:var(--ink)}
                    button{cursor:pointer;background:#19324d;color:#fff;border-color:#19324d}.trace{width:100%;text-align:left;border:1px solid var(--line);border-radius:8px;padding:10px;margin:8px 0;background:#fff;cursor:pointer}
                    .trace strong{display:block;font-size:13px}.trace small{display:block;color:var(--muted);margin-top:4px;overflow:hidden;text-overflow:ellipsis}
                    .stats{display:grid;grid-template-columns:repeat(4,minmax(110px,1fr));gap:10px;margin-bottom:18px}.stat{background:#fff;border:1px solid var(--line);border-radius:8px;padding:12px}.stat b{font-size:22px}
                    .timeline{position:relative;margin-left:8px}.event{position:relative;margin:0 0 12px 18px;padding:12px 14px;background:#fff;border:1px solid var(--line);border-radius:8px}
                    .event:before{content:"";position:absolute;left:-22px;top:16px;width:10px;height:10px;border-radius:50%;background:var(--ok);box-shadow:0 0 0 4px #e8f5e9}.event.ERROR:before{background:var(--bad);box-shadow:0 0 0 4px #fdecec}.event.WARNING:before{background:var(--warn);box-shadow:0 0 0 4px #fff4e5}
                    .event h3{margin:0 0 4px;font-size:15px}.event p{margin:0;color:var(--muted);font-size:13px}.details{margin-top:8px;white-space:pre-wrap;font-family:ui-monospace,Menlo,monospace;font-size:12px;color:#344054}
                    @media(max-width:860px){main{grid-template-columns:1fr}aside{border-right:0;border-bottom:1px solid var(--line)}.stats{grid-template-columns:1fr 1fr}}
                  </style>
                </head>
                <body>
                <header><h1>ChronoTrace</h1><button onclick="loadRecent()">Refresh</button></header>
                <main>
                  <aside>
                    <form onsubmit="search(event)">
                      <input id="uri" placeholder="URI">
                      <select id="status"><option value="">Any status</option><option>200</option><option>400</option><option>404</option><option>500</option></select>
                      <input id="user" placeholder="User">
                      <button>Search</button>
                    </form>
                    <div id="list"></div>
                  </aside>
                  <section class="viewer">
                    <div class="stats" id="stats"></div>
                    <div id="timeline"><p>Select a request to inspect its execution timeline.</p></div>
                  </section>
                </main>
                <script>
                  const ms=n=>Math.round((n||0)/1000000);
                  async function loadRecent(){const data=await fetch('/chronotrace/search?limit=50').then(r=>r.json());renderList(data);renderStats(data)}
                  async function search(e){e.preventDefault();const q=new URLSearchParams({limit:50});['uri','user','status'].forEach(id=>{const v=document.getElementById(id).value;if(v)q.set(id==='status'?'statusCode':id,v)});const data=await fetch('/chronotrace/search?'+q).then(r=>r.json());renderList(data);renderStats(data)}
                  function renderList(items){document.getElementById('list').innerHTML=items.map(t=>`<button class="trace" onclick="openTrace('${t.traceId}')"><strong>${t.request?.method||''} ${t.request?.uri||t.traceId}</strong><small>${t.traceId} · ${t.response?.status||''} · ${ms(t.metricsNanos?.TOTAL)} ms</small></button>`).join('')}
                  function renderStats(items){const failed=items.filter(t=>t.status==='ERROR').length;const slow=[...items].sort((a,b)=>ms(b.metricsNanos?.TOTAL)-ms(a.metricsNanos?.TOTAL))[0];document.getElementById('stats').innerHTML=`<div class="stat"><span>Recent</span><br><b>${items.length}</b></div><div class="stat"><span>Failed</span><br><b>${failed}</b></div><div class="stat"><span>Slowest</span><br><b>${slow?ms(slow.metricsNanos?.TOTAL):0} ms</b></div><div class="stat"><span>Errors</span><br><b>${failed}</b></div>`}
                  async function openTrace(id){const t=await fetch('/chronotrace/replay/'+id).then(r=>r.json());document.getElementById('timeline').innerHTML=`<h2>${t.request?.method||''} ${t.request?.uri||id}</h2><p>${id}</p><div class="timeline">${t.events.map(e=>`<article class="event ${e.status}"><h3>${e.component} · ${e.operation}</h3><p>${e.timestamp} · ${ms(e.durationNanos)} ms · ${e.type}</p><div class="details">${escapeHtml(JSON.stringify(e.details||{},null,2))}${e.exceptionMessage?'<br>'+escapeHtml(e.exceptionMessage):''}</div></article>`).join('')}</div>`}
                  function escapeHtml(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
                  loadRecent();
                </script>
                </body></html>
                """;
    }

    @GetMapping("/replay/{traceId}")
    public ResponseEntity<TraceTimeline> replay(@PathVariable("traceId") String traceId) {
        return storage.findByTraceId(traceId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/timeline/{traceId}")
    public ResponseEntity<?> timeline(@PathVariable("traceId") String traceId) {
        return storage.findByTraceId(traceId)
                .map(trace -> ResponseEntity.ok(trace.orderedEvents()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<TraceTimeline> search(@RequestParam(name = "traceId", required = false) String traceId,
                                      @RequestParam(name = "uri", required = false) String uri,
                                      @RequestParam(name = "user", required = false) String user,
                                      @RequestParam(name = "method", required = false) String method,
                                      @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                      @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                      @RequestParam(name = "statusCode", required = false) Integer statusCode,
                                      @RequestParam(name = "exception", required = false) Boolean exception,
                                      @RequestParam(name = "minDurationMillis", required = false) Long minDurationMillis,
                                      @RequestParam(name = "limit", defaultValue = "100") int limit) {
        return storage.search(new TraceSearchCriteria(traceId, uri, user, method, from, to, statusCode, exception, minDurationMillis), limit);
    }

    @GetMapping("/export/{traceId}")
    public ResponseEntity<String> export(@PathVariable("traceId") String traceId, @RequestParam(name = "format", defaultValue = "json") String format) {
        return storage.findByTraceId(traceId)
                .map(timeline -> {
                    TimelineExporter exporter = exporter(format);
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(exporter.contentType()))
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"chronotrace-" + traceId + "." + extension(format) + "\"")
                            .body(exporter.export(timeline));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        List<TraceTimeline> recent = storage.recent(200);
        long failed = recent.stream().filter(trace -> trace.getStatus().name().equals("ERROR")).count();
        double averageMillis = recent.stream()
                .mapToLong(trace -> trace.getMetricsNanos().getOrDefault("TOTAL", 0L))
                .average()
                .orElse(0) / 1_000_000.0;
        return Map.of("recent", recent.size(), "failed", failed, "averageMillis", averageMillis);
    }

    @GetMapping("/openapi-lite")
    public Map<String, Object> api() {
        return Map.of(
                "replay", "/chronotrace/replay/{traceId}",
                "timeline", "/chronotrace/timeline/{traceId}",
                "search", "/chronotrace/search",
                "export", "/chronotrace/export/{traceId}?format=json|html|markdown",
                "jsonMapper", objectMapper.getRegisteredModuleIds().stream().map(Object::toString).toList()
        );
    }

    private TimelineExporter exporter(String format) {
        return switch (format.toLowerCase(Locale.ROOT)) {
            case "html" -> htmlExporter;
            case "md", "markdown" -> markdownExporter;
            default -> jsonExporter;
        };
    }

    private String extension(String format) {
        return switch (format.toLowerCase(Locale.ROOT)) {
            case "html" -> "html";
            case "md", "markdown" -> "md";
            default -> "json";
        };
    }
}
