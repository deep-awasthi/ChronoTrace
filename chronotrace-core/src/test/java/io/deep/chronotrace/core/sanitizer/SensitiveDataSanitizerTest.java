package io.deep.chronotrace.core.sanitizer;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveDataSanitizerTest {
    @Test
    void masksSensitiveHeadersAndMapValues() {
        SensitiveDataSanitizer sanitizer = new SensitiveDataSanitizer(128);

        assertThat(sanitizer.sanitizeHeaders(Map.of("Authorization", "Bearer abc")).get("Authorization"))
                .isEqualTo(SensitiveDataSanitizer.MASK);
        assertThat((Map<String, Object>) sanitizer.sanitizeObject(Map.of("password", "secret", "name", "Ava")))
                .containsEntry("password", SensitiveDataSanitizer.MASK)
                .containsEntry("name", "Ava");
        assertThat(sanitizer.sanitizeText("{\"password\":\"secret\",\"token\":\"abc\",\"name\":\"Ava\"}"))
                .contains("\"password\":\"***MASKED***\"")
                .contains("\"token\":\"***MASKED***\"")
                .contains("\"name\":\"Ava\"");
    }
}
