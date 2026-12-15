package com.weblens.analyzer;

import com.weblens.enums.Category;
import com.weblens.model.Finding;
import com.weblens.service.WebsiteSnapshot;

import java.util.List;

/**
 * Strategy contract for category-specific website quality analyzers.
 */
public interface WebsiteAnalyzer {

    /**
     * Quality category owned by this analyzer.
     */
    Category getCategory();

    /**
     * Total number of distinct checks supported by this analyzer.
     */
    int getTotalCheckCount();

    /**
     * Number of checks that could actually be evaluated on the given snapshot.
     * Uncheckable properties are not counted as passing in scoring.
     */
    default int getEvaluatedCheckCount(WebsiteSnapshot snapshot) {
        return snapshot != null && snapshot.document() != null ? getTotalCheckCount() : 0;
    }

    /**
     * Inspects the fetched website snapshot and returns detected quality findings.
     */
    List<Finding> analyze(WebsiteSnapshot snapshot);
}
