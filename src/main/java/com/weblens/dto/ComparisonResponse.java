package com.weblens.dto;

import java.util.Map;

/**
 * Side-by-side comparison result between two website analyses.
 */
public record ComparisonResponse(
        AnalysisSummaryResponse first,
        AnalysisSummaryResponse second,
        Double overallScoreDelta,
        Map<String, Double> categoryScoreDeltas,
        int findingCountDelta,
        String summaryMessage
) {
}
