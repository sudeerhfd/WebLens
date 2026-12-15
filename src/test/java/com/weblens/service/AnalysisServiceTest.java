package com.weblens.service;

import com.weblens.analyzer.WebsiteAnalyzer;
import com.weblens.dto.AnalysisResponse;
import com.weblens.dto.ComparisonResponse;
import com.weblens.enums.AnalysisStatus;
import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.exception.ResourceNotFoundException;
import com.weblens.model.Analysis;
import com.weblens.model.CategoryScore;
import com.weblens.model.Finding;
import com.weblens.repository.AnalysisRepository;
import com.weblens.repository.FindingRepository;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {

    @Mock
    private WebsiteFetchService websiteFetchService;

    @Mock
    private AnalysisRepository analysisRepository;

    @Mock
    private FindingRepository findingRepository;

    @Mock
    private WebsiteAnalyzer performanceAnalyzer;

    @Mock
    private WebsiteAnalyzer accessibilityAnalyzer;

    private AnalysisService analysisService;

    @BeforeEach
    void setUp() {
        ScoringService scoringService = new ScoringService();
        analysisService = new AnalysisService(
                websiteFetchService,
                scoringService,
                List.of(performanceAnalyzer, accessibilityAnalyzer),
                analysisRepository,
                findingRepository
        );
    }

    @Test
    void analyzeUrl_shouldRunAnalyzersCalculateScoresAndPersist() {
        WebsiteSnapshot snapshot = new WebsiteSnapshot(
                "https://example.com", "https://example.com", 200, 120L, 2048L,
                Map.of("Content-Type", List.of("text/html")), Jsoup.parse("<html></html>"));
        when(websiteFetchService.fetch("https://example.com")).thenReturn(snapshot);

        when(performanceAnalyzer.getCategory()).thenReturn(Category.PERFORMANCE);
        when(performanceAnalyzer.getTotalCheckCount()).thenReturn(5);
        when(performanceAnalyzer.getEvaluatedCheckCount(snapshot)).thenReturn(5);
        when(performanceAnalyzer.analyze(snapshot)).thenReturn(List.of());

        Finding a11yFinding = Finding.builder()
                .category(Category.ACCESSIBILITY)
                .severity(Severity.CRITICAL)
                .title("Missing H1")
                .description("Desc")
                .recommendation("Rec")
                .build();
        when(accessibilityAnalyzer.getCategory()).thenReturn(Category.ACCESSIBILITY);
        when(accessibilityAnalyzer.getTotalCheckCount()).thenReturn(5);
        when(accessibilityAnalyzer.getEvaluatedCheckCount(snapshot)).thenReturn(5);
        when(accessibilityAnalyzer.analyze(snapshot)).thenReturn(List.of(a11yFinding));

        when(analysisRepository.save(any(Analysis.class))).thenAnswer(inv -> {
            Analysis saved = inv.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });
        when(findingRepository.findByAnalysisIdOrderByIdAsc(1L)).thenReturn(List.of(a11yFinding));

        AnalysisResponse response = analysisService.analyzeUrl("https://example.com");

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.status()).isEqualTo(AnalysisStatus.COMPLETED);
        assertThat(response.categoryScores().get("performance")).isEqualTo(100.0);
        assertThat(response.categoryScores().get("accessibility")).isEqualTo(90.0);
        assertThat(response.overallScore()).isEqualTo(95.0);
        verify(analysisRepository).save(any(Analysis.class));
    }

    @Test
    void compareAnalyses_shouldComputeScoreDeltas() {
        Analysis first = Analysis.builder()
                .id(1L)
                .websiteUrl("https://a.com")
                .overallScore(BigDecimal.valueOf(70.0))
                .status(AnalysisStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .categoryScores(List.of(
                        CategoryScore.builder().category(Category.PERFORMANCE).score(BigDecimal.valueOf(70.0)).build()
                ))
                .build();

        Analysis second = Analysis.builder()
                .id(2L)
                .websiteUrl("https://b.com")
                .overallScore(BigDecimal.valueOf(85.5))
                .status(AnalysisStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .categoryScores(List.of(
                        CategoryScore.builder().category(Category.PERFORMANCE).score(BigDecimal.valueOf(90.0)).build()
                ))
                .build();

        when(analysisRepository.findWithScoresById(1L)).thenReturn(Optional.of(first));
        when(analysisRepository.findWithScoresById(2L)).thenReturn(Optional.of(second));
        when(findingRepository.findByAnalysisIdOrderByIdAsc(1L)).thenReturn(List.of());
        when(findingRepository.findByAnalysisIdOrderByIdAsc(2L)).thenReturn(List.of());

        ComparisonResponse comparison = analysisService.compareAnalyses(1L, 2L);

        assertThat(comparison.overallScoreDelta()).isEqualTo(15.5);
        assertThat(comparison.categoryScoreDeltas().get("performance")).isEqualTo(20.0);
    }

    @Test
    void getAnalysisById_shouldThrowWhenMissing() {
        when(analysisRepository.findWithScoresById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.getAnalysisById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
