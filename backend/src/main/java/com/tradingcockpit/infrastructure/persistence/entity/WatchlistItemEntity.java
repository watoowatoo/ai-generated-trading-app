package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** One symbol on a watchlist. */
@Getter
@Setter
@Entity
@Table(name = "watchlist_items")
public class WatchlistItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "watchlist_id", nullable = false)
    private WatchlistEntity watchlist;

    @Column(nullable = false)
    private String symbol;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
