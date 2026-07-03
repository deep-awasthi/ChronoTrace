package io.deep.chronotrace.demo.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class ExternalCatalogService {
    private final RestTemplate restTemplate;

    public ExternalCatalogService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Map<?, ?> ping() {
        return restTemplate.getForObject("https://httpbin.org/json", Map.class);
    }
}
