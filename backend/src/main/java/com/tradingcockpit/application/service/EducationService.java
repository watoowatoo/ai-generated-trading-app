package com.tradingcockpit.application.service;

import com.tradingcockpit.infrastructure.persistence.entity.EducationalArticleEntity;
import com.tradingcockpit.infrastructure.persistence.repository.EducationalArticleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Beginner education content. */
@Service
public class EducationService {

    private final EducationalArticleRepository repository;

    public EducationService(EducationalArticleRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<EducationalArticleEntity> findAll() {
        return repository.findAllByOrderBySortOrderAsc();
    }

    @Transactional(readOnly = true)
    public EducationalArticleEntity require(String slug) {
        return repository.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Article not found: " + slug));
    }
}
