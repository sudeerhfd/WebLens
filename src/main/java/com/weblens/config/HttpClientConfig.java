package com.weblens.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Configures the shared Java {@link HttpClient} used to fetch target websites.
 */
@Configuration
public class HttpClientConfig {

    @Bean
    public HttpClient webLensHttpClient(
            @Value("${weblens.analyzer.connect-timeout-ms:8000}") long connectTimeoutMs) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                // Redirects are handled manually in WebsiteFetchService to enforce SSRF checks per hop.
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }
}
