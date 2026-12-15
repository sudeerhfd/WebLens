package com.weblens.service;

import com.weblens.enums.Category;
import com.weblens.model.Finding;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * Computes category quality scores and the weighted overall WebLens score.
 */
@Service
public class ScoringService {

    /**
     * Calculates a category score in [0, 100] from detected findings.
     */
    public double calculateCategoryScore(List<Finding> findings) {
        return calculateCategoryScore(findings, 1, 1);
    }

    /**
     * Calculates a category score accounting for both severity penalties and check coverage.
     * Uncheckable properties reduce coverage rather than being credited as passing.
     */
    public double calculateCategoryScore(List<Finding> findings, int evaluatedChecks, int totalChecks) {
        if (totalChecks <= 0 || evaluatedChecks <= 0) {
            return 0.0;
        }

        double penalty = findings == null ? 0.0 : findings.stream()
                .mapToDouble(f -> f.getSeverity().getPenalty())
                .sum();

        double rawScore = Math.max(0.0, Math.min(100.0, 100.0 - penalty));
        double coverageRatio = Math.min(1.0, (double) evaluatedChecks / totalChecks);
        double finalScore = rawScore * coverageRatio;

        return BigDecimal.valueOf(finalScore)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /**
     * Computes the weighted average across all configured categories.
     */
    public double calculateOverallScore(Map<Category, Double> categoryScores) {
        if (categoryScores == null || categoryScores.isEmpty()) {
            return 0.0;
        }

        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (Category category : Category.values()) {
            Double score = categoryScores.get(category);
            if (score != null) {
                weightedSum += score * category.getWeight();
                totalWeight += category.getWeight();
            }
        }

        if (totalWeight == 0.0) {
            return 0.0;
        }

        double overall = weightedSum / totalWeight;
        return BigDecimal.valueOf(overall)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
