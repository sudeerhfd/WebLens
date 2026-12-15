package com.weblens.model;

import com.weblens.enums.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Persistent entity storing the calculated score for a single category within an analysis.
 */
@Entity
@Table(name = "category_scores")
public class CategoryScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 32)
    private Category category;

    @Column(name = "score", nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "finding_count", nullable = false)
    private int findingCount;

    public CategoryScore() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Analysis getAnalysis() {
        return analysis;
    }

    public void setAnalysis(Analysis analysis) {
        this.analysis = analysis;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public int getFindingCount() {
        return findingCount;
    }

    public void setFindingCount(int findingCount) {
        this.findingCount = findingCount;
    }

    public static final class Builder {
        private final CategoryScore instance = new CategoryScore();

        public Builder id(Long id) {
            instance.setId(id);
            return this;
        }

        public Builder analysis(Analysis analysis) {
            instance.setAnalysis(analysis);
            return this;
        }

        public Builder category(Category category) {
            instance.setCategory(category);
            return this;
        }

        public Builder score(BigDecimal score) {
            instance.setScore(score);
            return this;
        }

        public Builder findingCount(int findingCount) {
            instance.setFindingCount(findingCount);
            return this;
        }

        public CategoryScore build() {
            return instance;
        }
    }
}
