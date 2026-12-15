package com.weblens.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standardized REST error payload.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationErrors
) {
}
