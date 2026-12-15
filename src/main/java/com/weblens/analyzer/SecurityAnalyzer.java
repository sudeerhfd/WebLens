package com.weblens.analyzer;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Evaluates foundational security posture: HTTPS usage, HTTP security headers
 * (HSTS, CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy), and mixed content.
 */
@Component
public class SecurityAnalyzer implements WebsiteAnalyzer {

    private static final int TOTAL_CHECKS = 7;

    @Override
    public Category getCategory() {
        return Category.SECURITY;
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
        int evaluated = 1; // HTTPS check is always possible from finalUrl
        if (snapshot.headers() != null && !snapshot.headers().isEmpty()) {
            evaluated += 5; // HSTS, CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy
        }
        if (snapshot.document() != null) {
            evaluated += 1; // Mixed content check
        }
        return Math.min(TOTAL_CHECKS, evaluated);
    }

    @Override
    public List<Finding> analyze(WebsiteSnapshot snapshot) {
        List<Finding> findings = new ArrayList<>();
        if (snapshot == null) {
            return findings;
        }

        boolean isHttps = snapshot.isHttps();
        if (!isHttps) {
            findings.add(finding(Severity.CRITICAL,
                    "Site HTTPS üzerinden sunulmuyor",
                    "Bağlantı şifrelenmemiş HTTP kullanıyor; veri gizliliği ve bütünlüğü risk altındadır.",
                    "Geçerli bir TLS/SSL sertifikası kurun ve tüm HTTP trafiğini HTTPS adresine kalıcı (301) yönlendirin."));
        }

        if (snapshot.headers() != null && !snapshot.headers().isEmpty()) {
            checkSecurityHeaders(snapshot, isHttps, findings);
        }

        if (isHttps && snapshot.document() != null) {
            checkMixedContent(snapshot.document(), findings);
        }

        return findings;
    }

    private void checkSecurityHeaders(WebsiteSnapshot snapshot, boolean isHttps, List<Finding> findings) {
        if (isHttps && snapshot.getHeader("Strict-Transport-Security").isEmpty()) {
            findings.add(finding(Severity.HIGH,
                    "Strict-Transport-Security (HSTS) başlığı eksik",
                    "HSTS olmadan kullanıcılar ilk bağlantıda HTTP düşürme (downgrade) saldırılarına açık kalabilir.",
                    "Strict-Transport-Security: max-age=31536000; includeSubDomains başlığını ekleyin."));
        }

        Optional<String> csp = snapshot.getHeader("Content-Security-Policy");
        if (csp.isEmpty()) {
            findings.add(finding(Severity.HIGH,
                    "Content-Security-Policy (CSP) başlığı eksik",
                    "CSP tanımlanmadığında XSS ve yetkisiz script enjeksiyonu riskleri artar.",
                    "İzin verilen script, stil ve kaynak kökenlerini sınırlayan bir Content-Security-Policy başlığı yapılandırın."));
        }

        Optional<String> xContentType = snapshot.getHeader("X-Content-Type-Options");
        if (xContentType.isEmpty() || !xContentType.get().equalsIgnoreCase("nosniff")) {
            findings.add(finding(Severity.MEDIUM,
                    "X-Content-Type-Options: nosniff başlığı eksik",
                    "Tarayıcı MIME-type tahminine (sniffing) izin verirse beklenmeyen içerikler çalıştırılabilir.",
                    "HTTP yanıtına X-Content-Type-Options: nosniff başlığını ekleyin."));
        }

        boolean hasFrameAncestors = csp.map(v -> v.toLowerCase(Locale.ROOT).contains("frame-ancestors")).orElse(false);
        if (snapshot.getHeader("X-Frame-Options").isEmpty() && !hasFrameAncestors) {
            findings.add(finding(Severity.MEDIUM,
                    "Clickjacking koruması (X-Frame-Options / frame-ancestors) eksik",
                    "Sayfanın başka siteler içinde iframe olarak gömülmesini engelleyen başlık bulunamadı.",
                    "X-Frame-Options: DENY (veya SAMEORIGIN) ya da CSP frame-ancestors yönergesini ekleyin."));
        }

        if (snapshot.getHeader("Referrer-Policy").isEmpty()) {
            findings.add(finding(Severity.LOW,
                    "Referrer-Policy başlığı eksik",
                    "Dış bağlantılara geçerken gönderilecek referrer bilgisinin kapsamı sınırlandırılmamış.",
                    "Referrer-Policy: strict-origin-when-cross-origin başlığını ekleyin."));
        }
    }

    private void checkMixedContent(Document doc, List<Finding> findings) {
        int mixedCount = doc.select("script[src^=http://], link[href^=http://], img[src^=http://]").size();
        if (mixedCount > 0) {
            findings.add(finding(Severity.HIGH,
                    "Karma içerik (Mixed Content) tespit edildi (" + mixedCount + " adet)",
                    "HTTPS sayfası içinde şifrelenmemiş http:// bağlantılı kaynaklar yükleniyor.",
                    "Tüm harici varlık URL'lerini https:// protokolüne güncelleyin."));
        }
    }

    private Finding finding(Severity severity, String title, String description, String recommendation) {
        return Finding.builder()
                .category(Category.SECURITY)
                .severity(severity)
                .title(title)
                .description(description)
                .recommendation(recommendation)
                .build();
    }
}
