package com.weblens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for triggering a new website quality analysis.
 */
public class AnalysisRequest {

    @NotBlank(message = "Analiz edilecek web sitesi URL adresi boş olamaz.")
    @Size(max = 2048, message = "URL en fazla 2048 karakter olabilir.")
    private String url;

    public AnalysisRequest() {
    }

    public AnalysisRequest(String url) {
        this.url = url;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
