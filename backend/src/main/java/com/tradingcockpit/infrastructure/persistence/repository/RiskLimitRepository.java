package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.RiskLimitEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiskLimitRepository extends JpaRepository<RiskLimitEntity, Long> {
    Optional<RiskLimitEntity> findByUserId(Long userId);
}
