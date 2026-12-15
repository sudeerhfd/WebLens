package com.weblens.service;

import com.weblens.exception.InvalidUrlException;
import com.weblens.exception.WebsiteFetchException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validates target URLs against SSRF rules, fetches HTML over HTTP/HTTPS,
 * measures response latency, and parses the document with Jsoup.
 */
@Service
public class WebsiteFetchService {

    private static final int MAX_REDIRECTS = 5;
    private static final Set<Integer> REDIRECT_STATUS_CODES = Set.of(301, 302, 303, 307, 308);

    @FunctionalInterface
    public interface DnsResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private final HttpClient httpClient;
    private final DnsResolver dnsResolver;
    private final long requestTimeoutMs;
    private final int maxHtmlBytes;
    private final String userAgent;

    @Autowired
    public WebsiteFetchService(
            HttpClient httpClient,
            @Value("${weblens.analyzer.request-timeout-ms:12000}") long requestTimeoutMs,
            @Value("${weblens.analyzer.max-html-bytes:5242880}") int maxHtmlBytes,
            @Value("${weblens.analyzer.user-agent:WebLens-Analyzer/1.0}") String userAgent) {
        this(httpClient, InetAddress::getAllByName, requestTimeoutMs, maxHtmlBytes, userAgent);
    }

    public WebsiteFetchService(
            HttpClient httpClient,
            DnsResolver dnsResolver,
            long requestTimeoutMs,
            int maxHtmlBytes,
            String userAgent) {
        this.httpClient = httpClient;
        this.dnsResolver = dnsResolver;
        this.requestTimeoutMs = requestTimeoutMs;
        this.maxHtmlBytes = maxHtmlBytes;
        this.userAgent = userAgent;
    }

    /**
     * Validates and normalizes a user-provided URL string.
     */
    public URI validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidUrlException("Analiz edilecek URL boş olamaz.");
        }

        String trimmed = rawUrl.trim();
        if (!trimmed.contains("://")) {
            trimmed = "https://" + trimmed;
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException ex) {
            throw new InvalidUrlException("Geçersiz URL formatı: " + rawUrl);
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new InvalidUrlException("Yalnızca HTTP ve HTTPS protokolleri desteklenir.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new InvalidUrlException("URL geçerli bir alan adı (host) içermelidir.");
        }

        validatePublicHost(host);
        return uri;
    }

    /**
     * Fetches the normalized URL, following safe redirects and measuring response time.
     */
    public WebsiteSnapshot fetch(String rawUrl) {
        URI initialUri = validateAndNormalizeUrl(rawUrl);
        URI currentUri = initialUri;
        long startNanos = System.nanoTime();

        try {
            for (int redirectCount = 0; redirectCount <= MAX_REDIRECTS; redirectCount++) {
                validatePublicHost(currentUri.getHost());

                HttpRequest request = HttpRequest.newBuilder(currentUri)
                        .GET()
                        .timeout(Duration.ofMillis(requestTimeoutMs))
                        .header("User-Agent", userAgent)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .build();

                HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
                int statusCode = response.statusCode();

                if (REDIRECT_STATUS_CODES.contains(statusCode)) {
                    String location = response.headers().firstValue("Location").orElse(null);
                    if (location == null || location.isBlank()) {
                        throw new WebsiteFetchException("Yönlendirme yanıtında Location başlığı bulunamadı.");
                    }
                    URI nextUri = currentUri.resolve(location.trim());
                    String nextScheme = nextUri.getScheme();
                    if (nextScheme == null || (!nextScheme.equalsIgnoreCase("http") && !nextScheme.equalsIgnoreCase("https"))) {
                        throw new InvalidUrlException("Güvenli olmayan yönlendirme protokolü reddedildi.");
                    }
                    if (nextUri.getHost() == null || nextUri.getHost().isBlank()) {
                        throw new InvalidUrlException("Geçersiz yönlendirme adresi.");
                    }
                    currentUri = nextUri;
                    continue;
                }

                long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
                byte[] bodyBytes = response.body() != null ? response.body() : new byte[0];

                if (bodyBytes.length > maxHtmlBytes) {
                    throw new WebsiteFetchException(
                            "Sayfa boyutu izin verilen sınırı aşıyor (" + (maxHtmlBytes / (1024 * 1024)) + " MB).");
                }

                String html = new String(bodyBytes, StandardCharsets.UTF_8);
                String finalUrl = currentUri.toString();
                Document document = Jsoup.parse(html, finalUrl);
                Map<String, List<String>> headers = response.headers().map();

                return new WebsiteSnapshot(
                        initialUri.toString(),
                        finalUrl,
                        statusCode,
                        elapsedMs,
                        bodyBytes.length,
                        headers,
                        document
                );
            }

            throw new WebsiteFetchException("Çok fazla HTTP yönlendirmesi tespit edildi (maksimum " + MAX_REDIRECTS + ").");
        } catch (InvalidUrlException | WebsiteFetchException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new WebsiteFetchException("Web sitesi isteği kesintiye uğradı.", ex);
        } catch (IOException ex) {
            throw new WebsiteFetchException("Web sitesine bağlanılamadı: " + ex.getMessage(), ex);
        }
    }

    private void validatePublicHost(String host) {
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (normalizedHost.equals("localhost")
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")) {
            throw new InvalidUrlException("Yerel veya özel ağ adresleri analiz edilemez: " + host);
        }

        InetAddress[] addresses;
        try {
            addresses = dnsResolver.resolve(host);
        } catch (UnknownHostException ex) {
            throw new WebsiteFetchException("Alan adı çözümlenemedi: " + host, ex);
        }

        if (addresses == null || addresses.length == 0) {
            throw new WebsiteFetchException("Alan adı için IP adresi bulunamadı: " + host);
        }

        for (InetAddress address : addresses) {
            if (isRestrictedAddress(address)) {
                throw new InvalidUrlException(
                        "Güvenlik nedeniyle iç ağ veya loopback IP adresleri analiz edilemez: " + host);
            }
        }
    }

    private boolean isRestrictedAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] raw = address.getAddress();
        // Block carrier-grade NAT (100.64.0.0/10) and IPv6 unique local addresses (fc00::/7)
        if (raw.length == 4) {
            int firstOctet = raw[0] & 0xFF;
            int secondOctet = raw[1] & 0xFF;
            if (firstOctet == 100 && secondOctet >= 64 && secondOctet <= 127) {
                return true;
            }
            return firstOctet == 0;
        }
        if (raw.length == 16) {
            int firstByte = raw[0] & 0xFF;
            return (firstByte & 0xFE) == 0xFC;
        }
        return false;
    }
}
