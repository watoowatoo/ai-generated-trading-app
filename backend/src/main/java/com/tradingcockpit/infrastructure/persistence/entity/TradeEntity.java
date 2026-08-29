package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** A completed round trip: entry and exit of one position. */
@Getter
@Setter
@Entity
@Table(name = "trades")
public class TradeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "position_id")
    private Long positionId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String side;

    @Column(name = "strategy_id")
    private String strategyId;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(name = "entry_price", nullable = false)
    private BigDecimal entryPrice;

    @Column(name = "exit_price", nullable = false)
    private BigDecimal exitPrice;

    @Column(nullable = false)
    private BigDecimal fees;

    @Column(nullable = false)
    private BigDecimal pnl;

    @Column(name = "r_multiple")
    private BigDecimal rMultiple;

    @Column(name = "planned_risk_amount")
    private BigDecimal plannedRiskAmount;

    @Column(name = "exit_reason")
    private String exitReason;

    @Column(name = "market_regime")
    private String marketRegime;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_at", nullable = false)
    private Instant closedAt;
}
