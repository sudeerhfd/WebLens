package com.weblens.service;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ScoringServiceTest {

    private final ScoringService scoringService = new ScoringService();

    @Test
    void calculateCategoryScore_shouldSubtractSeverityPenalties() {
        List<Finding> findings = List.of(
                Finding.builder().severity(Severity.CRITICAL).build(), // 10
                Finding.builder().severity(Severity.HIGH).build(),     // 7
                Finding.builder().severity(Severity.MEDIUM).build(),   // 4
                Finding.builder().severity(Severity.LOW).build()       // 1
        );

        double score = scoringService.calculateCategoryScore(findings);

        assertThat(score).isEqualTo(78.0);
    }

    @Test
    void calculateCategoryScore_shouldNeverDropBelowZero() {
        List<Finding> findings = List.of(
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build(),
                Finding.builder().severity(Severity.CRITICAL).build()
        );

        double score = scoringService.calculateCategoryScore(findings);

        assertThat(score).isZero();
    }

    @Test
    void calculateCategoryScore_shouldNotTreatUncheckablePropertiesAsPassing() {
        double uncheckableScore = scoringService.calculateCategoryScore(List.of(), 0, 5);
        double partialCoverageScore = scoringService.calculateCategoryScore(List.of(), 2, 5);

        assertThat(uncheckableScore).isZero();
        assertThat(partialCoverageScore).isEqualTo(40.0);
    }

    @Test
    void calculateOverallScore_shouldComputeWeightedAverage() {
        Map<Category, Double> scores = new EnumMap<>(Category.class);
        scores.put(Category.PERFORMANCE, 90.0);    // 27.0
        scores.put(Category.ACCESSIBILITY, 75.0);  // 22.5
        scores.put(Category.USABILITY, 80.0);      // 20.0
        scores.put(Category.SECURITY, 85.0);       // 12.75 -> total 82.25 -> 82.3

        double overall = scoringService.calculateOverallScore(scores);

        assertThat(overall).isEqualTo(82.3);
    }
}
