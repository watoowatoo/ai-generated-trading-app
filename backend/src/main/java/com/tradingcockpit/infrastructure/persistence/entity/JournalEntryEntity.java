package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** A trading journal entry: what was traded, why, and what was learned. */
@Getter
@Setter
@Entity
@Table(name = "journal_entries")
public class JournalEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "trade_id")
    private Long tradeId;

    @Column(nullable = false)
    private String symbol;

    @Column
    private String side;

    @Column(name = "strategy_id")
    private String strategyId;

    @Column
    private String setup;

    @Column(name = "entry_reason")
    private String entryReason;

    @Column(name = "exit_reason")
    private String exitReason;

    @Column(name = "emotional_state")
    private String emotionalState;

    @Column(name = "market_conditions")
    private String marketConditions;

    @Column
    private String mistakes;

    @Column(name = "what_went_well")
    private String whatWentWell;

    @Column
    private String notes;

    @Column(name = "screenshot_url")
    private String screenshotUrl;

    @Column(name = "planned_risk")
    private BigDecimal plannedRisk;

    @Column(name = "actual_risk")
    private BigDecimal actualRisk;

    @Column(name = "r_multiple")
    private BigDecimal rMultiple;

    @Column
    private BigDecimal pnl;

    @Column(name = "traded_at", nullable = false)
    private Instant tradedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
