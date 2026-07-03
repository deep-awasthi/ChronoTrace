package io.deep.chronotrace.demo.controller;

import io.deep.chronotrace.demo.service.ExternalCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DiagnosticsController {
    private final ExternalCatalogService externalCatalogService;

    public DiagnosticsController(ExternalCatalogService externalCatalogService) {
        this.externalCatalogService = externalCatalogService;
    }

    @GetMapping("/external/ping")
    public Map<?, ?> pingExternalApi() {
        return externalCatalogService.ping();
    }

    @GetMapping("/boom")
    public Map<String, String> boom() {
        throw new IllegalStateException("ChronoTrace demo exception");
    }
}
