package com.weblens.analyzer;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Evaluates usability indicators: empty/dead links, descriptive button labels,
 * mobile viewport configuration, and page metadata/favicon presence.
 */
@Component
public class UsabilityAnalyzer implements WebsiteAnalyzer {

    private static final int TOTAL_CHECKS = 4;

    @Override
    public Category getCategory() {
        return Category.USABILITY;
    }

    @Override
    public int getTotalCheckCount() {
        return TOTAL_CHECKS;
    }

    @Override
    public List<Finding> analyze(WebsiteSnapshot snapshot) {
        List<Finding> findings = new ArrayList<>();
        if (snapshot == null || snapshot.document() == null) {
            return findings;
        }

        Document doc = snapshot.document();
        checkEmptyOrDeadLinks(doc, findings);
        checkButtonDescriptions(doc, findings);
        checkMobileViewport(doc, findings);
        checkMetadataAndFavicon(doc, findings);

        return findings;
    }

    private void checkEmptyOrDeadLinks(Document doc, List<Finding> findings) {
        Elements links = doc.select("a");
        int emptyHrefCount = 0;
        int emptyTextCount = 0;

        for (Element link : links) {
            String href = link.attr("href").trim().toLowerCase(Locale.ROOT);
            if (href.isEmpty() || href.equals("#") || href.startsWith("javascript:")) {
                emptyHrefCount++;
            }

            boolean hasText = !link.text().isBlank();
            boolean hasAria = !link.attr("aria-label").isBlank() || !link.attr("title").isBlank();
            boolean hasAltImage = !link.select("img[alt]:not([alt=''])").isEmpty();
            if (!hasText && !hasAria && !hasAltImage) {
                emptyTextCount++;
            }
        }

        if (emptyHrefCount > 0) {
            Severity severity = emptyHrefCount >= 5 ? Severity.HIGH : Severity.MEDIUM;
            findings.add(finding(severity,
                    "Boş veya geçersiz hedefli bağlantılar (" + emptyHrefCount + " adet)",
                    "href özniteliği boş, yalnızca '#' veya 'javascript:' içeren bağlantılar kullanıcı beklentisini bozar.",
                    "Etkileşimli eylemler için <button> kullanın, bağlantılara ise gerçek hedef URL tanımlayın."));
        }

        if (emptyTextCount > 0) {
            findings.add(finding(Severity.MEDIUM,
                    "Açıklaması olmayan bağlantılar (" + emptyTextCount + " adet)",
                    "Görünür metni, aria-label veya alt metinli görseli olmayan bağlantılar ne işe yaradığını açıklamıyor.",
                    "Her bağlantıya anlamlı bağlantı metni veya aria-label ekleyin."));
        }
    }

    private void checkButtonDescriptions(Document doc, List<Finding> findings) {
        int undescribedButtons = 0;

        for (Element button : doc.select("button")) {
            boolean hasText = !button.text().isBlank();
            boolean hasAria = !button.attr("aria-label").isBlank() || !button.attr("title").isBlank();
            if (!hasText && !hasAria) {
                undescribedButtons++;
            }
        }

        for (Element inputBtn : doc.select("input[type=button], input[type=submit], input[type=reset]")) {
            boolean hasValue = !inputBtn.attr("value").isBlank();
            boolean hasAria = !inputBtn.attr("aria-label").isBlank();
            if (!hasValue && !hasAria) {
                undescribedButtons++;
            }
        }

        if (undescribedButtons > 0) {
            findings.add(finding(Severity.HIGH,
                    "Açıklaması eksik butonlar (" + undescribedButtons + " adet)",
                    "Yalnızca ikon içeren veya metni boş bırakılmış butonlar kullanıcılar için belirsizlik yaratır.",
                    "Tüm butonlara görünür etiket metni veya açıklayıcı aria-label ekleyin."));
        }
    }

    private void checkMobileViewport(Document doc, List<Finding> findings) {
        Element viewport = doc.selectFirst("meta[name=viewport]");
        if (viewport == null || viewport.attr("content").isBlank()) {
            findings.add(finding(Severity.CRITICAL,
                    "Mobil viewport meta etiketi eksik",
                    "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"> olmadan mobil cihazlarda sayfa ölçekleme bozulur.",
                    "<head> içine standart responsive viewport meta etiketini ekleyin."));
            return;
        }

        String content = viewport.attr("content").toLowerCase(Locale.ROOT);
        if (content.contains("user-scalable=no") || content.contains("maximum-scale=1")) {
            findings.add(finding(Severity.MEDIUM,
                    "Mobil yakınlaştırma (zoom) kısıtlanmış",
                    "Viewport ayarında yakınlaştırmanın kapatılması görme güçlüğü yaşayan kullanıcılar için kullanılabilirliği düşürür.",
                    "user-scalable=no ve maximum-scale=1 kısıtlamalarını kaldırın."));
        }
    }

    private void checkMetadataAndFavicon(Document doc, List<Finding> findings) {
        Element metaDesc = doc.selectFirst("meta[name=description]");
        if (metaDesc == null || metaDesc.attr("content").isBlank()) {
            findings.add(finding(Severity.LOW,
                    "Meta description etiketi eksik",
                    "Arama sonuçlarında ve paylaşımlarda sayfa özetini gösteren meta description tanımlı değil.",
                    "120-160 karakter arası özet sunan <meta name=\"description\"> etiketi ekleyin."));
        }

        Element favicon = doc.selectFirst("link[rel~=(?i)^(shortcut )?icon$]");
        if (favicon == null) {
            findings.add(finding(Severity.LOW,
                    "Favicon tanımı bulunamadı",
                    "Tarayıcı sekmesi ve yer imlerinde siteyi temsil eden simge bağlantısı tespit edilmedi.",
                    "<link rel=\"icon\" href=\"/favicon.ico\"> bağlantısını ekleyin."));
        }
    }

    private Finding finding(Severity severity, String title, String description, String recommendation) {
        return Finding.builder()
                .category(Category.USABILITY)
                .severity(severity)
                .title(title)
                .description(description)
                .recommendation(recommendation)
                .build();
    }
}
