package com.weblens.analyzer;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates performance metrics: server response time, HTML payload size,
 * external resource count, render-blocking scripts, and compression/caching headers.
 */
@Component
public class PerformanceAnalyzer implements WebsiteAnalyzer {

    private static final int TOTAL_CHECKS = 5;

    @Override
    public Category getCategory() {
        return Category.PERFORMANCE;
    }

    @Override
    public int getTotalCheckCount() {
        return TOTAL_CHECKS;
    }

    @Override
    public int getEvaluatedCheckCount(WebsiteSnapshot snapshot) {
        if (snapshot == null) {
            return 0;
        }
        int evaluated = 1; // responseTimeMs and htmlSizeBytes are always measurable once fetched
        if (snapshot.document() != null) {
            evaluated += 2; // resource count & render-blocking scripts
        }
        if (snapshot.headers() != null && !snapshot.headers().isEmpty()) {
            evaluated += 2; // compression & cache-control headers
        }
        return Math.min(TOTAL_CHECKS, evaluated);
    }

    @Override
    public List<Finding> analyze(WebsiteSnapshot snapshot) {
        List<Finding> findings = new ArrayList<>();
        if (snapshot == null) {
            return findings;
        }

        checkResponseTime(snapshot.responseTimeMs(), findings);
        checkHtmlSize(snapshot.htmlSizeBytes(), findings);

        Document doc = snapshot.document();
        if (doc != null) {
            checkResourceCount(doc, findings);
            checkRenderBlockingScripts(doc, findings);
        }

        if (snapshot.headers() != null && !snapshot.headers().isEmpty()) {
            checkCachingAndCompression(snapshot, findings);
        }

        return findings;
    }

    private void checkResponseTime(long responseTimeMs, List<Finding> findings) {
        if (responseTimeMs > 3000) {
            findings.add(finding(Severity.CRITICAL,
                    "Çok yüksek sunucu yanıt süresi (" + responseTimeMs + " ms)",
                    "Sunucu ilk HTML yanıtını 3 saniyeden uzun sürede döndürdü. Bu durum ilk boyama (FCP) süresini ciddi şekilde geciktirir.",
                    "Sunucu tarafı önbellekleme (Redis/HTTP cache), veritabanı sorgu optimizasyonu ve CDN kullanımını etkinleştirin."));
        } else if (responseTimeMs > 1500) {
            findings.add(finding(Severity.HIGH,
                    "Yüksek sunucu yanıt süresi (" + responseTimeMs + " ms)",
                    "HTML yanıt süresi önerilen 800 ms eşiğinin oldukça üzerinde.",
                    "TTFB süresini düşürmek için sayfa önbellekleme veya CDN katmanı ekleyin."));
        } else if (responseTimeMs > 800) {
            findings.add(finding(Severity.MEDIUM,
                    "Orta düzey sunucu yanıt süresi (" + responseTimeMs + " ms)",
                    "Sunucu yanıt süresi kabul edilebilir sınırda olsa da iyileştirilebilir.",
                    "Statik içerikler için CDN ve kenar önbellekleme politikalarını değerlendirin."));
        }
    }

    private void checkHtmlSize(long htmlSizeBytes, List<Finding> findings) {
        long sizeKb = htmlSizeBytes / 1024;
        if (htmlSizeBytes > 500 * 1024) {
            findings.add(finding(Severity.HIGH,
                    "Aşırı büyük HTML belgesi (" + sizeKb + " KB)",
                    "HTML belgesi 500 KB üzerinde. Büyük DOM ağaçları tarayıcı ayrıştırma ve bellek maliyetini artırır.",
                    "Gereksiz DOM düğümlerini azaltın, satır içi script/CSS bloklarını harici dosyalara taşıyın ve HTML küçültme uygulayın."));
        } else if (htmlSizeBytes > 200 * 1024) {
            findings.add(finding(Severity.MEDIUM,
                    "Büyük HTML belgesi (" + sizeKb + " KB)",
                    "HTML boyutu 200 KB üzerinde; mobil bağlantılarda ilk yüklemeyi yavaşlatabilir.",
                    "Tekrarlayan şablon parçalarını sadeleştirin ve HTML sıkıştırmayı doğrulayın."));
        } else if (htmlSizeBytes > 100 * 1024) {
            findings.add(finding(Severity.LOW,
                    "HTML boyutu optimize edilebilir (" + sizeKb + " KB)",
                    "HTML belgesi 100 KB eşiğinin üzerinde.",
                    "HTML minify ve kullanılmayan satır içi verilerin temizlenmesini değerlendirin."));
        }
    }

    private void checkResourceCount(Document doc, List<Finding> findings) {
        int scriptCount = doc.select("script[src]").size();
        int styleCount = doc.select("link[rel=stylesheet][href]").size();
        int imageCount = doc.select("img[src]").size();
        int totalResources = scriptCount + styleCount + imageCount;

        if (totalResources > 60) {
            findings.add(finding(Severity.HIGH,
                    "Çok fazla harici kaynak (" + totalResources + " adet)",
                    String.format("Sayfada %d script, %d stil dosyası ve %d görsel bağlantısı tespit edildi.",
                            scriptCount, styleCount, imageCount),
                    "Varlıkları birleştirin, kullanılmayan kütüphaneleri kaldırın ve görsellerde lazy-loading kullanın."));
        } else if (totalResources > 35) {
            findings.add(finding(Severity.MEDIUM,
                    "Yüksek harici kaynak sayısı (" + totalResources + " adet)",
                    String.format("Toplam %d harici varlık (%d JS, %d CSS, %d görsel) sayfa yükünü artırıyor.",
                            totalResources, scriptCount, styleCount, imageCount),
                    "Kritik olmayan görseller için loading=\"lazy\" ekleyin ve JS/CSS paketlerini optimize edin."));
        }
    }

    private void checkRenderBlockingScripts(Document doc, List<Finding> findings) {
        int blockingCount = doc.select("head script[src]:not([async]):not([defer]):not([type=module])").size();
        if (blockingCount > 0) {
            findings.add(finding(Severity.MEDIUM,
                    "Oluşturmayı engelleyen script etiketleri (" + blockingCount + " adet)",
                    "<head> içinde async veya defer özniteliği olmadan yüklenen harici JavaScript dosyaları tarayıcı çizimini durdurur.",
                    "Kritik olmayan script etiketlerine defer veya async ekleyin ya da gövde sonuna taşıyın."));
        }
    }

    private void checkCachingAndCompression(WebsiteSnapshot snapshot, List<Finding> findings) {
        Optional<String> cacheControl = snapshot.getHeader("Cache-Control");
        if (cacheControl.isEmpty()) {
            findings.add(finding(Severity.LOW,
                    "Cache-Control başlığı eksik",
                    "HTTP yanıtında Cache-Control başlığı bulunamadı; tekrar ziyaretlerde önbellek davranışı belirsiz kalabilir.",
                    "Statik ve HTML yanıtları için uygun Cache-Control yönergeleri tanımlayın."));
        }

        Optional<String> contentEncoding = snapshot.getHeader("Content-Encoding");
        if (snapshot.htmlSizeBytes() > 10 * 1024 && contentEncoding.isEmpty()) {
            findings.add(finding(Severity.LOW,
                    "HTTP sıkıştırma başlığı tespit edilmedi",
                    "10 KB üzerindeki HTML yanıtında Content-Encoding (gzip/br) başlığı gözlemlenmedi.",
                    "Web sunucunuzda veya ters vekil katmanında Brotli ya da Gzip sıkıştırmayı etkinleştirin."));
        }
    }

    private Finding finding(Severity severity, String title, String description, String recommendation) {
        return Finding.builder()
                .category(Category.PERFORMANCE)
                .severity(severity)
                .title(title)
                .description(description)
                .recommendation(recommendation)
                .build();
    }
}
