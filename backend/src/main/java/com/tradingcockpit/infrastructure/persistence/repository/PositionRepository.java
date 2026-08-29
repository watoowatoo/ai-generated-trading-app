package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.PositionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PositionRepository extends JpaRepository<PositionEntity, Long> {
    List<PositionEntity> findByUserIdAndStatus(Long userId, String status);

    Optional<PositionEntity> findByIdAndUserId(Long id, Long userId);
}
