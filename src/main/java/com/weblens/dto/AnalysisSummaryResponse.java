package com.weblens.dto;

import com.weblens.enums.AnalysisStatus;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Compact summary DTO for analysis history listings and comparisons.
 */
public record AnalysisSummaryResponse(
        Long id,
        String url,
        AnalysisStatus status,
        Double overallScore,
        Long responseTimeMs,
        Long htmlSizeBytes,
        Integer httpStatusCode,
        int findingCount,
        LocalDateTime createdAt,
        Map<String, Double> categoryScores
) {
}
