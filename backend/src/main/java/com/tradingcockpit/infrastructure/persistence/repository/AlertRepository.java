package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.AlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<AlertEntity, Long> {
    List<AlertEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<AlertEntity> findByIdAndUserId(Long id, Long userId);
}
