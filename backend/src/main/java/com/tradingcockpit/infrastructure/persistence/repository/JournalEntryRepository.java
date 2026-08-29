package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.JournalEntryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JournalEntryRepository extends JpaRepository<JournalEntryEntity, Long> {
    Page<JournalEntryEntity> findByUserId(Long userId, Pageable pageable);

    List<JournalEntryEntity> findByUserIdOrderByTradedAtDesc(Long userId);
}
