package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A stored backtest run. The full result (trades, equity curve, metrics for the in-sample and
 * out-of-sample periods) is stored as JSON so the schema does not have to change when the
 * metric set evolves.
 */
@Getter
@Setter
@Entity
@Table(name = "backtests")
public class BacktestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String timeframe;

    @Column(name = "strategy_id", nullable = false)
    private String strategyId;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "starting_capital", nullable = false)
    private BigDecimal startingCapital;

    @Column(name = "risk_per_trade_percent", nullable = false)
    private BigDecimal riskPerTradePercent;

    @Column(name = "fee_per_trade", nullable = false)
    private BigDecimal feePerTrade;

    @Column(name = "fee_percent", nullable = false)
    private BigDecimal feePercent;

    @Column(name = "slippage_percent", nullable = false)
    private BigDecimal slippagePercent;

    @Column(name = "net_pnl")
    private BigDecimal netPnl;

    @Column(name = "total_trades")
    private Integer totalTrades;

    @Column(name = "win_rate_percent")
    private BigDecimal winRatePercent;

    @Lob
    @Column(name = "result_json")
    private String resultJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
