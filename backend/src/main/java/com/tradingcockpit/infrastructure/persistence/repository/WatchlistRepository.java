package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.WatchlistEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<WatchlistEntity, Long> {
    List<WatchlistEntity> findByUserIdOrderByIdAsc(Long userId);

    Optional<WatchlistEntity> findByIdAndUserId(Long id, Long userId);
}
