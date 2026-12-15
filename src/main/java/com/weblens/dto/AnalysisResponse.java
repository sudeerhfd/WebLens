package com.weblens.dto;

import com.weblens.enums.AnalysisStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Complete analysis result DTO including category breakdown, severity stats, and findings.
 */
public record AnalysisResponse(
        Long id,
        String url,
        AnalysisStatus status,
        Double overallScore,
        Long responseTimeMs,
        Long htmlSizeBytes,
        Integer httpStatusCode,
        LocalDateTime createdAt,
        Map<String, Double> categoryScores,
        Map<String, Long> severityCounts,
        List<FindingResponse> findings
) {
}
