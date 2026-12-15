package com.weblens;

import com.weblens.service.WebsiteFetchService;
import com.weblens.service.WebsiteSnapshot;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebLensIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WebsiteFetchService websiteFetchService;

    @Test
    void fullFlow_createAnalyzePersistAndRenderViews() throws Exception {
        String html = """
                <!DOCTYPE html>
                <html lang="tr">
                <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>Demo Site</title>
                </head>
                <body>
                    <h1>WebLens Demo</h1>
                    <a href="/contact">İletişim</a>
                    <button type="button">Gönder</button>
                </body>
                </html>
                """;

        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://demo.example",
                "https://demo.example",
                200,
                140L,
                html.length(),
                Map.of("Content-Type", List.of("text/html")),
                Jsoup.parse(html, "https://demo.example")
        );
        when(websiteFetchService.fetch("https://demo.example")).thenReturn(snapshot);

        // 1. Create via REST API -> persists to H2
        mockMvc.perform(post("/api/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://demo.example\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("https://demo.example"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 2. Render Thymeleaf pages
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://demo.example")));

        mockMvc.perform(get("/history"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("WebLens")));

        mockMvc.perform(get("/analyses/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Genel Kalite Puan")));

        mockMvc.perform(get("/compare").param("firstId", "1").param("secondId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kategori Bazl")));
    }
}
