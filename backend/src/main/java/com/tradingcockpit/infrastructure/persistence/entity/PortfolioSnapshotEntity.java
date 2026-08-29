package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Point of the account equity curve. */
@Getter
@Setter
@Entity
@Table(name = "portfolio_snapshots")
public class PortfolioSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "taken_at", nullable = false)
    private Instant takenAt;

    @Column(nullable = false)
    private BigDecimal equity;

    @Column(nullable = false)
    private BigDecimal cash;

    @Column(name = "open_pnl", nullable = false)
    private BigDecimal openPnl;
}
