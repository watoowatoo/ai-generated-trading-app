package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Tradable instrument, synchronised from the configured market data provider. */
@Getter
@Setter
@Entity
@Table(name = "instruments")
public class InstrumentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String symbol;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String exchange;

    @Column(nullable = false)
    private String currency;

    @Column(name = "asset_type", nullable = false)
    private String assetType;

    @Column(name = "tick_size", nullable = false)
    private BigDecimal tickSize;

    @Column(name = "is_index", nullable = false)
    private boolean index;

    @Column(nullable = false)
    private String provider;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
