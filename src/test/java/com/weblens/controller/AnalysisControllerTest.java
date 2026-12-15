package com.weblens.controller;

import com.weblens.dto.AnalysisResponse;
import com.weblens.dto.AnalysisSummaryResponse;
import com.weblens.dto.ComparisonResponse;
import com.weblens.dto.FindingResponse;
import com.weblens.enums.AnalysisStatus;
import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.exception.ResourceNotFoundException;
import com.weblens.service.AnalysisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnalysisController.class)
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisService analysisService;

    @Test
    void createAnalysis_shouldReturn201WithScores() throws Exception {
        AnalysisResponse response = new AnalysisResponse(
                1L, "https://example.com", AnalysisStatus.COMPLETED, 82.5,
                140L, 4096L, 200, LocalDateTime.now(),
                Map.of("performance", 90.0, "accessibility", 75.0, "usability", 80.0, "security", 85.0),
                Map.of("CRITICAL", 0L, "HIGH", 1L, "MEDIUM", 1L, "LOW", 0L),
                List.of()
        );
        when(analysisService.analyzeUrl("https://example.com")).thenReturn(response);

        mockMvc.perform(post("/api/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.overallScore").value(82.5))
                .andExpect(jsonPath("$.categoryScores.performance").value(90.0));
    }

    @Test
    void createAnalysis_shouldReturn400WhenUrlBlank() throws Exception {
        mockMvc.perform(post("/api/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.url").exists());
    }

    @Test
    void getAnalysis_shouldReturn404WhenNotFound() throws Exception {
        when(analysisService.getAnalysisById(999L))
                .thenThrow(new ResourceNotFoundException("Analiz bulunamadı: id=999"));

        mockMvc.perform(get("/api/analyses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getFindingsAndCompareAndDelete_shouldWorkCleanly() throws Exception {
        when(analysisService.getFindings(1L, Category.SECURITY, null))
                .thenReturn(List.of(new FindingResponse(
                        10L, Category.SECURITY, "Güvenlik", Severity.HIGH, "Yüksek", 7,
                        "HSTS eksik", "Açıklama", "Öneri")));

        AnalysisSummaryResponse s1 = new AnalysisSummaryResponse(
                1L, "https://a.com", AnalysisStatus.COMPLETED, 70.0, 200L, 1024L, 200, 3, LocalDateTime.now(),
                Map.of("performance", 70.0, "accessibility", 70.0, "usability", 70.0, "security", 70.0));
        AnalysisSummaryResponse s2 = new AnalysisSummaryResponse(
                2L, "https://b.com", AnalysisStatus.COMPLETED, 85.0, 100L, 1024L, 200, 1, LocalDateTime.now(),
                Map.of("performance", 90.0, "accessibility", 85.0, "usability", 85.0, "security", 80.0));
        when(analysisService.compareAnalyses(1L, 2L))
                .thenReturn(new ComparisonResponse(s1, s2, 15.0, Map.of("performance", 20.0), -2, "Özet"));
        doNothing().when(analysisService).deleteAnalysis(1L);

        mockMvc.perform(get("/api/analyses/1/findings").param("category", "SECURITY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].severity").value("HIGH"));

        mockMvc.perform(get("/api/analyses/compare").param("firstId", "1").param("secondId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallScoreDelta").value(15.0));

        mockMvc.perform(delete("/api/analyses/1"))
                .andExpect(status().isNoContent());
    }
}
