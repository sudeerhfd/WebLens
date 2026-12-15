package com.weblens.dto;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;

/**
 * DTO representing a single audit finding returned by the API and UI.
 */
public record FindingResponse(
        Long id,
        Category category,
        String categoryDisplayName,
        Severity severity,
        String severityDisplayName,
        int penalty,
        String title,
        String description,
        String recommendation
) {
}
