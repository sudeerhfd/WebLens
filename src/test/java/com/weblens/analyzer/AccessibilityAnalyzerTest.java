package com.weblens.analyzer;

import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AccessibilityAnalyzerTest {

    private final AccessibilityAnalyzer analyzer = new AccessibilityAnalyzer();

    @Test
    void analyze_shouldPassWellStructuredAccessibleDocument() {
        String html = """
                <!DOCTYPE html>
                <html lang="tr">
                <head><title>Örnek Sayfa</title></head>
                <body>
                    <h1>Ana Başlık</h1>
                    <h2>Alt Başlık</h2>
                    <img src="/hero.png" alt="Ürün görseli">
                    <form>
                        <label for="email">E-posta</label>
                        <input id="email" type="email">
                    </form>
                </body>
                </html>
                """;
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200, 100L, html.length(), Map.of(), Jsoup.parse(html));

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).isEmpty();
    }

    @Test
    void analyze_shouldDetectMissingAltLangTitleH1AndFormLabels() {
        String html = """
                <html>
                <head></head>
                <body>
                    <h2>Alt Başlık</h2>
                    <h4>Atlanan Başlık</h4>
                    <img src="/pic.jpg">
                    <input type="text" placeholder="Adınız">
                </body>
                </html>
                """;
        Document doc = Jsoup.parse(html);
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200, 100L, html.length(), Map.of(), doc);

        List<Finding> findings = analyzer.analyze(snapshot);

        assertThat(findings).hasSize(6);
    }
}
