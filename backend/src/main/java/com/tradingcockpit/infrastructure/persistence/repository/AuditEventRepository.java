package com.tradingcockpit.infrastructure.persistence.repository;

import com.tradingcockpit.infrastructure.persistence.entity.AuditEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, Long> {
    List<AuditEventEntity> findTop100ByUserIdOrderByCreatedAtDesc(Long userId);
}
