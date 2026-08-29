package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Audit trail of important trading actions. Only identifiers and trade parameters are stored,
 * never credentials or other sensitive user data.
 */
@Getter
@Setter
@Entity
@Table(name = "audit_events")
public class AuditEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column
    private String symbol;

    @Column
    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
