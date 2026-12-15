package com.weblens.service;

import org.jsoup.nodes.Document;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable snapshot of a fetched web page containing HTTP metadata and parsed HTML DOM.
 */
public record WebsiteSnapshot(
        String requestedUrl,
        String finalUrl,
        int httpStatusCode,
        long responseTimeMs,
        long htmlSizeBytes,
        Map<String, List<String>> headers,
        Document document
) {

    /**
     * Looks up the first header value matching the given name case-insensitively.
     */
    public Optional<String> getHeader(String headerName) {
        if (headers == null || headerName == null) {
            return Optional.empty();
        }
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getKey().equalsIgnoreCase(headerName))
                .map(Map.Entry::getValue)
                .filter(values -> values != null && !values.isEmpty())
                .map(List::getFirst)
                .findFirst();
    }

    /**
     * Returns true when the final resolved URL uses HTTPS.
     */
    public boolean isHttps() {
        return finalUrl != null && finalUrl.toLowerCase(Locale.ROOT).startsWith("https://");
    }
}
