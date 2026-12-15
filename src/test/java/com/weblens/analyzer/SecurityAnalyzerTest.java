package com.weblens.analyzer;

import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityAnalyzerTest {

    private final SecurityAnalyzer analyzer = new SecurityAnalyzer();

    @Test
    void analyze_shouldPassWhenHttpsAndAllSecurityHeadersPresent() {
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com",
                "https://example.com",
                200,
                100L,
                1024L,
                Map.of(
                        "Strict-Transport-Security", List.of("max-age=31536000"),
                        "Content-Security-Policy", List.of("default-src 'self'"),
                        "X-Content-Type-Options", List.of("nosniff"),
                        "X-Frame-Options", List.of("DENY"),
                        "Referrer-Policy", List.of("strict-origin-when-cross-origin")
                ),
                Jsoup.parse("<html><body><img src=\"https://cdn.example.com/a.png\"></body></html>")
        );

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).isEmpty();
    }

    @Test
    void analyze_shouldFlagHttpAndMissingHeadersAndMixedContent() {
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "http://example.com",
                "http://example.com",
                200,
                100L,
                1024L,
                Map.of("Content-Type", List.of("text/html")),
                Jsoup.parse("<html><body><script src=\"http://cdn.example.com/a.js\"></script></body></html>")
        );

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).extracting(Finding::getSeverity)
                .contains(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW);
    }
}
