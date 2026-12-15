package com.weblens.repository;

import com.weblens.enums.Category;
import com.weblens.enums.Severity;
import com.weblens.model.Finding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link Finding} records.
 */
@Repository
public interface FindingRepository extends JpaRepository<Finding, Long> {

    List<Finding> findByAnalysisIdOrderByIdAsc(Long analysisId);

    List<Finding> findByAnalysisIdAndCategoryOrderByIdAsc(Long analysisId, Category category);

    List<Finding> findByAnalysisIdAndSeverityOrderByIdAsc(Long analysisId, Severity severity);

    List<Finding> findByAnalysisIdAndCategoryAndSeverityOrderByIdAsc(
            Long analysisId, Category category, Severity severity);
}
