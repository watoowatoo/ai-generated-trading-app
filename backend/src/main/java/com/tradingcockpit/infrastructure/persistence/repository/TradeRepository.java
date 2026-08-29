package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.TradeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface TradeRepository extends JpaRepository<TradeEntity, Long> {
    List<TradeEntity> findByUserIdOrderByClosedAtDesc(Long userId);

    List<TradeEntity> findByUserIdAndClosedAtBetweenOrderByClosedAtAsc(Long userId, Instant from, Instant to);
}
