package com.weblens.repository;

import com.weblens.model.Analysis;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Analysis} records.
 */
@Repository
public interface AnalysisRepository extends JpaRepository<Analysis, Long> {

    @EntityGraph(attributePaths = {"categoryScores"})
    List<Analysis> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"categoryScores"})
    List<Analysis> findByWebsiteUrlContainingIgnoreCaseOrderByCreatedAtDesc(String urlFragment);

    @EntityGraph(attributePaths = {"categoryScores"})
    Optional<Analysis> findWithScoresById(Long id);
}
