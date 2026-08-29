package com.tradingcockpit.domain.risk;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * The rules a user sets for themselves. The risk engine enforces them before every simulated
 * order so they cannot be bypassed by accident.
 *
 * @param maxRiskPerTradePercent      maximum percentage of equity risked on one trade
 * @param maxDailyLossAmount          maximum realised loss allowed per trading day
 * @param maxTradesPerDay             hard cap on the number of trades per day
 * @param maxPositionValue            maximum notional value of a single position
 * @param maxPortfolioExposurePercent maximum share of equity that may be exposed at once
 * @param maxConsecutiveLosses        number of losing trades after which trading is blocked
 * @param minRiskRewardRatio          minimum acceptable planned risk/reward ratio
 * @param maxDrawdownPercent          maximum drawdown from the equity peak
 * @param sessionStart                start of the user's own trading session (exchange time)
 * @param sessionEnd                  end of the user's own trading session (exchange time)
 * @param tradeCooldownMinutes        minimum time between two trades, to slow down tilt
 */
public record RiskLimits(
        BigDecimal maxRiskPerTradePercent,
        BigDecimal maxDailyLossAmount,
        int maxTradesPerDay,
        BigDecimal maxPositionValue,
        BigDecimal maxPortfolioExposurePercent,
        int maxConsecutiveLosses,
        BigDecimal minRiskRewardRatio,
        BigDecimal maxDrawdownPercent,
        LocalTime sessionStart,
        LocalTime sessionEnd,
        int tradeCooldownMinutes
) {

    /** Conservative defaults for a beginner account. */
    public static RiskLimits beginnerDefaults(BigDecimal accountBalance) {
        return new RiskLimits(
                BigDecimal.valueOf(1.0),
                accountBalance.multiply(BigDecimal.valueOf(0.03)),
                3,
                accountBalance.multiply(BigDecimal.valueOf(0.5)),
                BigDecimal.valueOf(50),
                3,
                BigDecimal.valueOf(1.5),
                BigDecimal.valueOf(10),
                LocalTime.of(9, 30),
                LocalTime.of(16, 0),
                5);
    }
}
