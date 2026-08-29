package com.tradingcockpit.application.service;

import com.tradingcockpit.infrastructure.persistence.entity.AuditEventEntity;
import com.tradingcockpit.infrastructure.persistence.repository.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Audit trail for important trading actions.
 *
 * <p>Only identifiers and trade parameters are recorded. Passwords, tokens and other sensitive
 * data are never written to the audit log or to the application log.</p>
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEventRepository repository;
    private final Clock clock;

    public AuditService(AuditEventRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void record(Long userId, String eventType, String symbol, String detail) {
        AuditEventEntity event = new AuditEventEntity();
        event.setUserId(userId);
        event.setEventType(eventType);
        event.setSymbol(symbol);
        event.setDetail(detail == null ? null : detail.substring(0, Math.min(detail.length(), 2000)));
        event.setCreatedAt(clock.instant());
        repository.save(event);
        log.info("audit event={} userId={} symbol={}", eventType, userId, symbol);
    }
}
