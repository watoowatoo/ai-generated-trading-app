package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

/** The user's own risk rules, enforced by the risk engine. */
@Getter
@Setter
@Entity
@Table(name = "risk_limits")
public class RiskLimitEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "max_risk_per_trade_percent", nullable = false)
    private BigDecimal maxRiskPerTradePercent;

    @Column(name = "max_daily_loss_amount", nullable = false)
    private BigDecimal maxDailyLossAmount;

    @Column(name = "max_trades_per_day", nullable = false)
    private int maxTradesPerDay;

    @Column(name = "max_position_value", nullable = false)
    private BigDecimal maxPositionValue;

    @Column(name = "max_portfolio_exposure_percent", nullable = false)
    private BigDecimal maxPortfolioExposurePercent;

    @Column(name = "max_consecutive_losses", nullable = false)
    private int maxConsecutiveLosses;

    @Column(name = "min_risk_reward_ratio", nullable = false)
    private BigDecimal minRiskRewardRatio;

    @Column(name = "max_drawdown_percent", nullable = false)
    private BigDecimal maxDrawdownPercent;

    @Column(name = "session_start", nullable = false)
    private LocalTime sessionStart;

    @Column(name = "session_end", nullable = false)
    private LocalTime sessionEnd;

    @Column(name = "trade_cooldown_minutes", nullable = false)
    private int tradeCooldownMinutes;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
