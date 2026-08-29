package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.InstrumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InstrumentRepository extends JpaRepository<InstrumentEntity, Long> {
    Optional<InstrumentEntity> findBySymbolIgnoreCase(String symbol);

    List<InstrumentEntity> findByNameContainingIgnoreCaseOrSymbolContainingIgnoreCaseOrderBySymbolAsc(
            String name, String symbol);

    List<InstrumentEntity> findAllByOrderBySymbolAsc();
}
