package com.weblens.service;

import com.weblens.exception.InvalidUrlException;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WebsiteFetchServiceTest {

    private WebsiteFetchService createService(HttpClient httpClient, byte[] resolvedIp) {
        WebsiteFetchService.DnsResolver resolver = host ->
                new InetAddress[]{InetAddress.getByAddress(host, resolvedIp)};
        return new WebsiteFetchService(httpClient, resolver, 5000, 1024 * 1024, "WebLens-Test");
    }

    @Test
    void validateAndNormalizeUrl_shouldAddHttpsWhenSchemeMissing() {
        WebsiteFetchService service = createService(mock(HttpClient.class), new byte[]{93, (byte) 184, (byte) 216, 34});

        URI uri = service.validateAndNormalizeUrl("example.com");

        assertThat(uri.toString()).isEqualTo("https://example.com");
    }

    @Test
    void validateAndNormalizeUrl_shouldRejectUnsupportedProtocols() {
        WebsiteFetchService service = createService(mock(HttpClient.class), new byte[]{93, (byte) 184, (byte) 216, 34});

        assertThatThrownBy(() -> service.validateAndNormalizeUrl("ftp://example.com/file"))
                .isInstanceOf(InvalidUrlException.class);
        assertThatThrownBy(() -> service.validateAndNormalizeUrl("javascript:alert(1)"))
                .isInstanceOf(InvalidUrlException.class);
    }

    @Test
    void validateAndNormalizeUrl_shouldBlockLocalhostAndPrivateIpAddresses() {
        WebsiteFetchService loopbackService = createService(mock(HttpClient.class), new byte[]{127, 0, 0, 1});
        WebsiteFetchService privateNetworkService = createService(mock(HttpClient.class), new byte[]{10, 0, 0, 5});
        WebsiteFetchService metadataService = createService(mock(HttpClient.class), new byte[]{(byte) 169, (byte) 254, (byte) 169, (byte) 254});

        assertThatThrownBy(() -> loopbackService.validateAndNormalizeUrl("http://localhost:8080"))
                .isInstanceOf(InvalidUrlException.class);
        assertThatThrownBy(() -> loopbackService.validateAndNormalizeUrl("http://127.0.0.1"))
                .isInstanceOf(InvalidUrlException.class);
        assertThatThrownBy(() -> privateNetworkService.validateAndNormalizeUrl("http://internal.corp"))
                .isInstanceOf(InvalidUrlException.class);
        assertThatThrownBy(() -> metadataService.validateAndNormalizeUrl("http://metadata.example"))
                .isInstanceOf(InvalidUrlException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void fetch_shouldParseHtmlAndReturnSnapshot() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<byte[]> response = mock(HttpResponse.class);
        byte[] html = "<!DOCTYPE html><html lang=\"en\"><head><title>Example</title></head><body><h1>Hello</h1></body></html>"
                .getBytes(StandardCharsets.UTF_8);

        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(html);
        when(response.headers()).thenReturn(HttpHeaders.of(
                Map.of("Content-Type", List.of("text/html; charset=UTF-8")),
                (k, v) -> true));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        WebsiteFetchService service = createService(httpClient, new byte[]{93, (byte) 184, (byte) 216, 34});

        WebsiteSnapshot snapshot = service.fetch("https://example.com");

        assertThat(snapshot.httpStatusCode()).isEqualTo(200);
        assertThat(snapshot.htmlSizeBytes()).isEqualTo(html.length);
        assertThat(snapshot.document().title()).isEqualTo("Example");
        assertThat(snapshot.isHttps()).isTrue();
    }
}
