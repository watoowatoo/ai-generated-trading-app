package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.BacktestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BacktestRepository extends JpaRepository<BacktestEntity, Long> {
    List<BacktestEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<BacktestEntity> findByIdAndUserId(Long id, Long userId);
}
