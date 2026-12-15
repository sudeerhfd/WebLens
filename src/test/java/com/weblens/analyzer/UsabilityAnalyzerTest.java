package com.weblens.analyzer;

import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UsabilityAnalyzerTest {

    private final UsabilityAnalyzer analyzer = new UsabilityAnalyzer();

    @Test
    void analyze_shouldPassResponsivePageWithValidLinksAndButtons() {
        String html = """
                <html>
                <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <meta name="description" content="WebLens kaliteli web analizi">
                    <link rel="icon" href="/favicon.ico">
                </head>
                <body>
                    <a href="/about">Hakkımızda</a>
                    <button type="button">Gönder</button>
                </body>
                </html>
                """;
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200, 100L, html.length(), Map.of(), Jsoup.parse(html));

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).isEmpty();
    }

    @Test
    void analyze_shouldFlagMissingViewportEmptyLinksAndUndescribedButtons() {
        String html = """
                <html>
                <head></head>
                <body>
                    <a href="#"></a>
                    <button></button>
                </body>
                </html>
                """;
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200, 100L, html.length(), Map.of(), Jsoup.parse(html));

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).extracting(Finding::getSeverity)
                .contains(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW);
    }
}
