package com.tradingcockpit.domain.backtest;

import java.math.BigDecimal;
import java.util.List;

/**
 * Statistics of a backtest run.
 *
 * <p>{@link #DISCLAIMER} is stored with every result and must be displayed next to it:
 * historical simulation results are not a forecast.</p>
 */
public record BacktestResult(
        String symbol,
        String strategyId,
        BigDecimal startingCapital,
        BigDecimal endingCapital,
        BigDecimal netPnl,
        int totalTrades,
        int winningTrades,
        int losingTrades,
        BigDecimal winRatePercent,
        BigDecimal averageWin,
        BigDecimal averageLoss,
        BigDecimal profitFactor,
        BigDecimal expectancy,
        BigDecimal averageRMultiple,
        BigDecimal largestWin,
        BigDecimal largestLoss,
        int maxConsecutiveWins,
        int maxConsecutiveLosses,
        BigDecimal maxDrawdownAmount,
        BigDecimal maxDrawdownPercent,
        BigDecimal sharpeRatio,
        BigDecimal totalFees,
        List<BacktestTrade> trades,
        List<EquityPoint> equityCurve
) {

    public static final String DISCLAIMER =
            "Historical simulation only. Past performance does not guarantee future results. "
                    + "Results depend on the data, the fee and slippage model and the chosen period, "
                    + "and a strategy that performed well historically can lose money in the future.";

    public BacktestResult {
        trades = List.copyOf(trades);
        equityCurve = List.copyOf(equityCurve);
    }

    public String disclaimer() {
        return DISCLAIMER;
    }
}
