package com.weblens.service;

import com.weblens.analyzer.WebsiteAnalyzer;
import com.weblens.dto.AnalysisResponse;
import com.weblens.dto.AnalysisSummaryResponse;
import com.weblens.dto.ComparisonResponse;
import com.weblens.dto.FindingResponse;
import com.weblens.enums.AnalysisStatus;
import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.exception.InvalidUrlException;
import com.weblens.exception.ResourceNotFoundException;
import com.weblens.model.Analysis;
import com.weblens.model.CategoryScore;
import com.weblens.model.Finding;
import com.weblens.repository.AnalysisRepository;
import com.weblens.repository.FindingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orchestrates website fetching, execution of category analyzers, scoring,
 * persistence, history retrieval, and comparison workflows.
 */
@Service
public class AnalysisService {

    private final WebsiteFetchService websiteFetchService;
    private final ScoringService scoringService;
    private final List<WebsiteAnalyzer> analyzers;
    private final AnalysisRepository analysisRepository;
    private final FindingRepository findingRepository;

    public AnalysisService(
            WebsiteFetchService websiteFetchService,
            ScoringService scoringService,
            List<WebsiteAnalyzer> analyzers,
            AnalysisRepository analysisRepository,
            FindingRepository findingRepository) {
        this.websiteFetchService = websiteFetchService;
        this.scoringService = scoringService;
        this.analyzers = analyzers;
        this.analysisRepository = analysisRepository;
        this.findingRepository = findingRepository;
    }

    /**
     * Fetches a website, runs all analyzers, calculates quality scores, and persists the result.
     */
    @Transactional
    public AnalysisResponse analyzeUrl(String rawUrl) {
        WebsiteSnapshot snapshot = websiteFetchService.fetch(rawUrl);

        Analysis analysis = Analysis.builder()
                .websiteUrl(snapshot.finalUrl())
                .responseTimeMs(snapshot.responseTimeMs())
                .htmlSizeBytes(snapshot.htmlSizeBytes())
                .httpStatusCode(snapshot.httpStatusCode())
                .status(AnalysisStatus.COMPLETED)
                .build();

        Map<Category, Double> computedScores = new EnumMap<>(Category.class);

        for (WebsiteAnalyzer analyzer : analyzers) {
            Category category = analyzer.getCategory();
            List<Finding> categoryFindings = analyzer.analyze(snapshot);
            for (Finding finding : categoryFindings) {
                analysis.addFinding(finding);
            }

            int evaluatedChecks = analyzer.getEvaluatedCheckCount(snapshot);
            int totalChecks = analyzer.getTotalCheckCount();
            double score = scoringService.calculateCategoryScore(categoryFindings, evaluatedChecks, totalChecks);
            computedScores.put(category, score);

            CategoryScore categoryScore = CategoryScore.builder()
                    .category(category)
                    .score(BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP))
                    .findingCount(categoryFindings.size())
                    .build();
            analysis.addCategoryScore(categoryScore);
        }

        double overallScore = scoringService.calculateOverallScore(computedScores);
        analysis.setOverallScore(BigDecimal.valueOf(overallScore).setScale(2, RoundingMode.HALF_UP));

        Analysis saved = analysisRepository.save(analysis);
        return toAnalysisResponse(saved);
    }

    /**
     * Returns all past analyses ordered newest first, optionally filtered by URL substring.
     */
    @Transactional(readOnly = true)
    public List<AnalysisSummaryResponse> getAllAnalyses(String query) {
        List<Analysis> analyses = (query != null && !query.isBlank())
                ? analysisRepository.findByWebsiteUrlContainingIgnoreCaseOrderByCreatedAtDesc(query.trim())
                : analysisRepository.findAllByOrderByCreatedAtDesc();

        return analyses.stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    /**
     * Retrieves full details and findings for a single analysis.
     */
    @Transactional(readOnly = true)
    public AnalysisResponse getAnalysisById(Long id) {
        Analysis analysis = findAnalysisOrThrow(id);
        return toAnalysisResponse(analysis);
    }

    /**
     * Lists findings for an analysis with optional category and severity filters.
     */
    @Transactional(readOnly = true)
    public List<FindingResponse> getFindings(Long analysisId, Category category, Severity severity) {
        if (!analysisRepository.existsById(analysisId)) {
            throw new ResourceNotFoundException("Analiz bulunamadı: id=" + analysisId);
        }

        List<Finding> findings;
        if (category != null && severity != null) {
            findings = findingRepository.findByAnalysisIdAndCategoryAndSeverityOrderByIdAsc(analysisId, category, severity);
        } else if (category != null) {
            findings = findingRepository.findByAnalysisIdAndCategoryOrderByIdAsc(analysisId, category);
        } else if (severity != null) {
            findings = findingRepository.findByAnalysisIdAndSeverityOrderByIdAsc(analysisId, severity);
        } else {
            findings = findingRepository.findByAnalysisIdOrderByIdAsc(analysisId);
        }

        return findings.stream()
                .map(this::toFindingResponse)
                .toList();
    }

    /**
     * Compares two analyses and calculates overall and per-category score deltas (second - first).
     */
    @Transactional(readOnly = true)
    public ComparisonResponse compareAnalyses(Long firstId, Long secondId) {
        if (firstId == null || secondId == null) {
            throw new InvalidUrlException("Karşılaştırma için iki analiz kimliği (firstId ve secondId) gereklidir.");
        }

        Analysis first = findAnalysisOrThrow(firstId);
        Analysis second = findAnalysisOrThrow(secondId);

        AnalysisSummaryResponse firstSummary = toSummaryResponse(first);
        AnalysisSummaryResponse secondSummary = toSummaryResponse(second);

        double firstOverall = firstSummary.overallScore() != null ? firstSummary.overallScore() : 0.0;
        double secondOverall = secondSummary.overallScore() != null ? secondSummary.overallScore() : 0.0;
        double overallDelta = roundOneDecimal(secondOverall - firstOverall);

        Map<String, Double> categoryDeltas = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            String key = category.getKey();
            double s1 = firstSummary.categoryScores().getOrDefault(key, 0.0);
            double s2 = secondSummary.categoryScores().getOrDefault(key, 0.0);
            categoryDeltas.put(key, roundOneDecimal(s2 - s1));
        }

        int findingDelta = secondSummary.findingCount() - firstSummary.findingCount();
        String summaryMessage = buildComparisonMessage(firstSummary, secondSummary, overallDelta);

        return new ComparisonResponse(
                firstSummary,
                secondSummary,
                overallDelta,
                categoryDeltas,
                findingDelta,
                summaryMessage
        );
    }

    /**
     * Deletes an analysis and its cascaded scores/findings.
     */
    @Transactional
    public void deleteAnalysis(Long id) {
        Analysis analysis = findAnalysisOrThrow(id);
        analysisRepository.delete(analysis);
    }

    private Analysis findAnalysisOrThrow(Long id) {
        return analysisRepository.findWithScoresById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Analiz bulunamadı: id=" + id));
    }

    private AnalysisResponse toAnalysisResponse(Analysis analysis) {
        List<Finding> findings = findingRepository.findByAnalysisIdOrderByIdAsc(analysis.getId());
        Map<String, Double> categoryScoreMap = extractCategoryScoreMap(analysis);
        Map<String, Long> severityCounts = buildSeverityCounts(findings);

        List<FindingResponse> findingResponses = findings.stream()
                .map(this::toFindingResponse)
                .toList();

        return new AnalysisResponse(
                analysis.getId(),
                analysis.getWebsiteUrl(),
                analysis.getStatus(),
                analysis.getOverallScore() != null ? analysis.getOverallScore().doubleValue() : 0.0,
                analysis.getResponseTimeMs(),
                analysis.getHtmlSizeBytes(),
                analysis.getHttpStatusCode(),
                analysis.getCreatedAt(),
                categoryScoreMap,
                severityCounts,
                findingResponses
        );
    }

    private AnalysisSummaryResponse toSummaryResponse(Analysis analysis) {
        int findingCount = findingRepository.findByAnalysisIdOrderByIdAsc(analysis.getId()).size();
        return new AnalysisSummaryResponse(
                analysis.getId(),
                analysis.getWebsiteUrl(),
                analysis.getStatus(),
                analysis.getOverallScore() != null ? analysis.getOverallScore().doubleValue() : 0.0,
                analysis.getResponseTimeMs(),
                analysis.getHtmlSizeBytes(),
                analysis.getHttpStatusCode(),
                findingCount,
                analysis.getCreatedAt(),
                extractCategoryScoreMap(analysis)
        );
    }

    private Map<String, Double> extractCategoryScoreMap(Analysis analysis) {
        Map<String, Double> map = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            map.put(category.getKey(), 0.0);
        }
        for (CategoryScore cs : analysis.getCategoryScores()) {
            map.put(cs.getCategory().getKey(), cs.getScore().doubleValue());
        }
        return map;
    }

    private Map<String, Long> buildSeverityCounts(List<Finding> findings) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Severity severity : Severity.values()) {
            long count = findings.stream().filter(f -> f.getSeverity() == severity).count();
            counts.put(severity.name(), count);
        }
        return counts;
    }

    private FindingResponse toFindingResponse(Finding finding) {
        return new FindingResponse(
                finding.getId(),
                finding.getCategory(),
                finding.getCategory().getDisplayName(),
                finding.getSeverity(),
                finding.getSeverity().getDisplayName(),
                finding.getSeverity().getPenalty(),
                finding.getTitle(),
                finding.getDescription(),
                finding.getRecommendation()
        );
    }

    private String buildComparisonMessage(
            AnalysisSummaryResponse first, AnalysisSummaryResponse second, double overallDelta) {
        if (overallDelta > 0) {
            return String.format("%s (#%d), %s (#%d) analizine göre genel kalitede +%.1f puan daha yüksek.",
                    second.url(), second.id(), first.url(), first.id(), overallDelta);
        }
        if (overallDelta < 0) {
            return String.format("%s (#%d), %s (#%d) analizine göre genel kalitede %.1f puan daha düşük.",
                    second.url(), second.id(), first.url(), first.id(), overallDelta);
        }
        return "Her iki analiz de aynı genel kalite puanına sahip.";
    }

    private double roundOneDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
