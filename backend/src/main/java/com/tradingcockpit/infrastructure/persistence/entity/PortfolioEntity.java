package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Paper trading account of a user. */
@Getter
@Setter
@Entity
@Table(name = "portfolios")
public class PortfolioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private String name = "Paper account";

    @Column(nullable = false)
    private String mode = "PAPER";

    @Column(name = "starting_capital", nullable = false)
    private BigDecimal startingCapital;

    @Column(nullable = false)
    private BigDecimal cash;

    @Column(name = "peak_equity", nullable = false)
    private BigDecimal peakEquity;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
