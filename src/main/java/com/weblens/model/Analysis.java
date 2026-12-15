package com.weblens.model;

import com.weblens.enums.AnalysisStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistent entity representing a single website quality analysis run.
 */
@Entity
@Table(name = "analyses")
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "website_url", nullable = false, length = 2048)
    private String websiteUrl;

    @Column(name = "overall_score", precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Column(name = "html_size_bytes")
    private Long htmlSizeBytes;

    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AnalysisStatus status;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Finding> findings = new ArrayList<>();

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<CategoryScore> categoryScores = new ArrayList<>();

    public Analysis() {
    }

    public static Builder builder() {
        return new Builder();
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = AnalysisStatus.PENDING;
        }
    }

    /**
     * Associates a finding with this analysis and maintains bidirectional consistency.
     */
    public void addFinding(Finding finding) {
        findings.add(finding);
        finding.setAnalysis(this);
    }

    /**
     * Associates a category score with this analysis and maintains bidirectional consistency.
     */
    public void addCategoryScore(CategoryScore categoryScore) {
        categoryScores.add(categoryScore);
        categoryScore.setAnalysis(this);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public BigDecimal getOverallScore() {
        return overallScore;
    }

    public void setOverallScore(BigDecimal overallScore) {
        this.overallScore = overallScore;
    }

    public Long getResponseTimeMs() {
        return responseTimeMs;
    }

    public void setResponseTimeMs(Long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    public Long getHtmlSizeBytes() {
        return htmlSizeBytes;
    }

    public void setHtmlSizeBytes(Long htmlSizeBytes) {
        this.htmlSizeBytes = htmlSizeBytes;
    }

    public Integer getHttpStatusCode() {
        return httpStatusCode;
    }

    public void setHttpStatusCode(Integer httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public AnalysisStatus getStatus() {
        return status;
    }

    public void setStatus(AnalysisStatus status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public List<Finding> getFindings() {
        return findings;
    }

    public void setFindings(List<Finding> findings) {
        this.findings = findings != null ? findings : new ArrayList<>();
    }

    public List<CategoryScore> getCategoryScores() {
        return categoryScores;
    }

    public void setCategoryScores(List<CategoryScore> categoryScores) {
        this.categoryScores = categoryScores != null ? categoryScores : new ArrayList<>();
    }

    public static final class Builder {
        private final Analysis instance = new Analysis();

        public Builder id(Long id) {
            instance.setId(id);
            return this;
        }

        public Builder websiteUrl(String websiteUrl) {
            instance.setWebsiteUrl(websiteUrl);
            return this;
        }

        public Builder overallScore(BigDecimal overallScore) {
            instance.setOverallScore(overallScore);
            return this;
        }

        public Builder responseTimeMs(Long responseTimeMs) {
            instance.setResponseTimeMs(responseTimeMs);
            return this;
        }

        public Builder htmlSizeBytes(Long htmlSizeBytes) {
            instance.setHtmlSizeBytes(htmlSizeBytes);
            return this;
        }

        public Builder httpStatusCode(Integer httpStatusCode) {
            instance.setHttpStatusCode(httpStatusCode);
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            instance.setCreatedAt(createdAt);
            return this;
        }

        public Builder status(AnalysisStatus status) {
            instance.setStatus(status);
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            instance.setErrorMessage(errorMessage);
            return this;
        }

        public Builder findings(List<Finding> findings) {
            instance.setFindings(findings);
            return this;
        }

        public Builder categoryScores(List<CategoryScore> categoryScores) {
            instance.setCategoryScores(categoryScores);
            return this;
        }

        public Analysis build() {
            return instance;
        }
    }
}
