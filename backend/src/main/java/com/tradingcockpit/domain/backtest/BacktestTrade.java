package com.tradingcockpit.domain.backtest;

import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;
import java.time.Instant;

/** A single simulated trade produced by the backtesting engine. */
public record BacktestTrade(
        String symbol,
        Side side,
        String strategyId,
        Instant entryTime,
        BigDecimal entryPrice,
        Instant exitTime,
        BigDecimal exitPrice,
        BigDecimal quantity,
        BigDecimal stopLoss,
        BigDecimal takeProfit,
        BigDecimal plannedRiskAmount,
        BigDecimal fees,
        BigDecimal pnl,
        BigDecimal rMultiple,
        String exitReason
) {
    public boolean isWinner() {
        return pnl.signum() > 0;
    }
}
