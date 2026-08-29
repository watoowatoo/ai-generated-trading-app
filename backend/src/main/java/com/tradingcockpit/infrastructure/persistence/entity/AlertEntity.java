package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** A configurable, explainable alert. */
@Getter
@Setter
@Entity
@Table(name = "alerts")
public class AlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String type;

    @Column
    private BigDecimal level;

    @Column
    private String note;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean triggered;

    @Column(name = "triggered_at")
    private Instant triggeredAt;

    @Column
    private String explanation;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
