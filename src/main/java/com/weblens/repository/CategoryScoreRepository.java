package com.weblens.repository;

import com.weblens.model.CategoryScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link CategoryScore} records.
 */
@Repository
public interface CategoryScoreRepository extends JpaRepository<CategoryScore, Long> {

    List<CategoryScore> findByAnalysisId(Long analysisId);
}
