package com.weblens.analyzer;

import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceAnalyzerTest {

    private final PerformanceAnalyzer analyzer = new PerformanceAnalyzer();

    @Test
    void analyze_shouldReturnNoFindingsForFastLightweightPageWithHeaders() {
        Document doc = Jsoup.parse("<html><head><script src=\"app.js\" defer></script></head><body><h1>OK</h1></body></html>");
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200,
                180L, 4096L,
                Map.of("Cache-Control", List.of("max-age=3600"), "Content-Encoding", List.of("gzip")),
                doc
        );

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).isEmpty();
    }

    @Test
    void analyze_shouldFlagSlowResponseLargeHtmlAndBlockingScripts() {
        Document doc = Jsoup.parse("<html><head><script src=\"blocking.js\"></script></head><body></body></html>");
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200,
                3500L, 550 * 1024L,
                Map.of("Content-Type", List.of("text/html")),
                doc
        );

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).extracting(Finding::getSeverity)
                .contains(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW);
    }
}
