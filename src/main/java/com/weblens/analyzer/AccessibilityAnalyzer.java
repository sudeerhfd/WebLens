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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Evaluates accessibility checks: image alt attributes, heading hierarchy,
 * form input labels, HTML lang attribute, and document title.
 */
@Component
public class AccessibilityAnalyzer implements WebsiteAnalyzer {

    private static final int TOTAL_CHECKS = 5;

    @Override
    public Category getCategory() {
        return Category.ACCESSIBILITY;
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
        checkImageAltAttributes(doc, findings);
        checkHeadingHierarchy(doc, findings);
        checkFormLabels(doc, findings);
        checkDocumentLanguage(doc, findings);
        checkDocumentTitle(doc, findings);

        return findings;
    }

    private void checkImageAltAttributes(Document doc, List<Finding> findings) {
        Elements images = doc.select("img");
        if (images.isEmpty()) {
            return;
        }

        long missingAltCount = images.stream()
                .filter(img -> !img.hasAttr("alt"))
                .count();

        if (missingAltCount > 0) {
            Severity severity = missingAltCount >= 5 ? Severity.HIGH : Severity.MEDIUM;
            findings.add(finding(severity,
                    "Alt metni eksik görseller (" + missingAltCount + " / " + images.size() + ")",
                    "Ekran okuyucular alt özniteliği olmayan görsellerin içeriğini kullanıcılara aktaramaz.",
                    "Anlamlı görsellere açıklayıcı alt=\"...\" metni ekleyin; dekoratif görseller için alt=\"\" kullanın."));
        }
    }

    private void checkHeadingHierarchy(Document doc, List<Finding> findings) {
        Elements h1Elements = doc.select("h1");
        if (h1Elements.isEmpty()) {
            findings.add(finding(Severity.HIGH,
                    "Sayfada ana başlık (<h1>) bulunamadı",
                    "Belgede H1 başlığı yer almıyor. Yardımcı teknolojiler sayfa yapısını anlamak için ana başlığa güvenir.",
                    "Sayfanın ana konusunu özetleyen tek bir <h1> başlığı ekleyin."));
        } else if (h1Elements.size() > 1) {
            findings.add(finding(Severity.LOW,
                    "Birden fazla <h1> başlığı (" + h1Elements.size() + " adet)",
                    "Sayfada birden fazla H1 etiketi kullanılmış; semantik belge hiyerarşisini bulanıklaştırabilir.",
                    "Ana başlık için tek bir <h1> bırakıp alt bölümlerde <h2>-<h6> kullanın."));
        }

        Elements headings = doc.select("h1, h2, h3, h4, h5, h6");
        int previousLevel = 0;
        boolean skippedLevel = false;
        for (Element heading : headings) {
            int currentLevel = Integer.parseInt(heading.tagName().substring(1));
            if (previousLevel > 0 && currentLevel - previousLevel > 1) {
                skippedLevel = true;
                break;
            }
            previousLevel = currentLevel;
        }

        if (skippedLevel) {
            findings.add(finding(Severity.MEDIUM,
                    "Başlık hiyerarşisinde seviye atlaması var",
                    "Başlık etiketleri sırayla ilerlemiyor (örneğin <h1> ardından doğrudan <h3> geliyor).",
                    "Ekran okuyucu navigasyonunu korumak için başlık seviyelerini kademeli (h1 -> h2 -> h3) kullanın."));
        }
    }

    private void checkFormLabels(Document doc, List<Finding> findings) {
        Set<String> labelForIds = new HashSet<>();
        for (Element label : doc.select("label[for]")) {
            String forAttr = label.attr("for").trim();
            if (!forAttr.isEmpty()) {
                labelForIds.add(forAttr);
            }
        }

        Elements formControls = doc.select("input:not([type=hidden]):not([type=submit]):not([type=button]):not([type=reset]):not([type=image]), select, textarea");
        int unlabeledCount = 0;
        for (Element control : formControls) {
            String id = control.id();
            boolean hasForLabel = !id.isEmpty() && labelForIds.contains(id);
            boolean wrappedByLabel = control.closest("label") != null;
            boolean hasAria = !control.attr("aria-label").isBlank() || !control.attr("aria-labelledby").isBlank();
            if (!hasForLabel && !wrappedByLabel && !hasAria) {
                unlabeledCount++;
            }
        }

        if (unlabeledCount > 0) {
            findings.add(finding(Severity.HIGH,
                    "Etiketsiz form alanları (" + unlabeledCount + " adet)",
                    "Bazı giriş alanlarının ilişkili <label> veya aria-label tanımları eksik. Placeholder tek başına yeterli değildir.",
                    "Her form alanı için eşleşen <label for=\"...\"> veya aria-label özniteliği tanımlayın."));
        }
    }

    private void checkDocumentLanguage(Document doc, List<Finding> findings) {
        Element html = doc.selectFirst("html");
        if (html == null || html.attr("lang").isBlank()) {
            findings.add(finding(Severity.MEDIUM,
                    "<html> etiketinde lang özniteliği eksik",
                    "Belge dili belirtilmediğinde ekran okuyucular yanlış telaffuz profili kullanabilir.",
                    "<html lang=\"tr\"> veya sayfa diline uygun ISO dil kodunu ekleyin."));
        }
    }

    private void checkDocumentTitle(Document doc, List<Finding> findings) {
        String title = doc.title();
        if (title == null || title.isBlank()) {
            findings.add(finding(Severity.HIGH,
                    "Sayfa başlığı (<title>) eksik veya boş",
                    "Tarayıcı sekmesi ve ekran okuyucular için sayfanın amacını belirten başlık tanımlanmamış.",
                    "<head> bölümüne anlamlı ve benzersiz bir <title> etiketi ekleyin."));
        }
    }

    private Finding finding(Severity severity, String title, String description, String recommendation) {
        return Finding.builder()
                .category(Category.ACCESSIBILITY)
                .severity(severity)
                .title(title)
                .description(description)
                .recommendation(recommendation)
                .build();
    }
}
