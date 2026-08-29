package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.EducationalArticleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EducationalArticleRepository extends JpaRepository<EducationalArticleEntity, Long> {
    List<EducationalArticleEntity> findAllByOrderBySortOrderAsc();

    Optional<EducationalArticleEntity> findBySlug(String slug);
}
