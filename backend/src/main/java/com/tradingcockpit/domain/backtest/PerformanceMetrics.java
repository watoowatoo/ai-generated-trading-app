package com.tradingcockpit.domain.backtest;

import com.tradingcockpit.domain.indicator.Indicators;
import com.tradingcockpit.domain.model.Prices;

import java.math.BigDecimal;
import java.util.List;

/**
 * Turns a list of simulated trades and an equity curve into the performance statistics a
 * trader needs. Kept separate from the engine so the metrics can be unit tested on hand
 * written trade lists.
 */
public final class PerformanceMetrics {

    private PerformanceMetrics() {
    }

    public static BacktestResult summarise(String symbol, String strategyId, BigDecimal startingCapital,
                                           List<BacktestTrade> trades, List<EquityPoint> equityCurve) {
        int wins = 0;
        int losses = 0;
        BigDecimal grossProfit = BigDecimal.ZERO;
        BigDecimal grossLoss = BigDecimal.ZERO;
        BigDecimal netPnl = BigDecimal.ZERO;
        BigDecimal fees = BigDecimal.ZERO;
        BigDecimal largestWin = BigDecimal.ZERO;
        BigDecimal largestLoss = BigDecimal.ZERO;
        BigDecimal rSum = BigDecimal.ZERO;
        int rCount = 0;
        int consecutiveWins = 0;
        int consecutiveLosses = 0;
        int maxConsecutiveWins = 0;
        int maxConsecutiveLosses = 0;

        for (BacktestTrade trade : trades) {
            netPnl = netPnl.add(trade.pnl());
            fees = fees.add(trade.fees());
            if (trade.rMultiple() != null) {
                rSum = rSum.add(trade.rMultiple());
                rCount++;
            }
            if (trade.pnl().signum() > 0) {
                wins++;
                grossProfit = grossProfit.add(trade.pnl());
                largestWin = largestWin.max(trade.pnl());
                consecutiveWins++;
                consecutiveLosses = 0;
            } else {
                losses++;
                grossLoss = grossLoss.add(trade.pnl().abs());
                largestLoss = largestLoss.max(trade.pnl().abs());
                consecutiveLosses++;
                consecutiveWins = 0;
            }
            maxConsecutiveWins = Math.max(maxConsecutiveWins, consecutiveWins);
            maxConsecutiveLosses = Math.max(maxConsecutiveLosses, consecutiveLosses);
        }

        int total = trades.size();
        BigDecimal winRate = total == 0 ? BigDecimal.ZERO
                : Prices.divide(BigDecimal.valueOf(wins), BigDecimal.valueOf(total))
                        .multiply(BigDecimal.valueOf(100)).setScale(2, Prices.ROUNDING);
        BigDecimal averageWin = wins == 0 ? BigDecimal.ZERO
                : Prices.money(Prices.divide(grossProfit, BigDecimal.valueOf(wins)));
        BigDecimal averageLoss = losses == 0 ? BigDecimal.ZERO
                : Prices.money(Prices.divide(grossLoss, BigDecimal.valueOf(losses)));
        // Profit factor is undefined without losses; reporting it as zero would be misleading,
        // so a run without losing trades reports the gross profit as the factor's numerator only
        // when at least one loss exists.
        BigDecimal profitFactor = grossLoss.signum() == 0
                ? (grossProfit.signum() == 0 ? BigDecimal.ZERO : null)
                : Prices.divide(grossProfit, grossLoss).setScale(2, Prices.ROUNDING);
        // Expectancy: average profit or loss per trade, in money.
        BigDecimal expectancy = total == 0 ? BigDecimal.ZERO
                : Prices.money(Prices.divide(netPnl, BigDecimal.valueOf(total)));
        BigDecimal averageR = rCount == 0 ? BigDecimal.ZERO
                : Prices.divide(rSum, BigDecimal.valueOf(rCount)).setScale(2, Prices.ROUNDING);

        Drawdown drawdown = maxDrawdown(equityCurve);
        BigDecimal sharpe = sharpeRatio(equityCurve);

        BigDecimal endingCapital = equityCurve.isEmpty()
                ? startingCapital
                : equityCurve.get(equityCurve.size() - 1).equity();

        return new BacktestResult(
                symbol,
                strategyId,
                Prices.money(startingCapital),
                Prices.money(endingCapital),
                Prices.money(netPnl),
                total,
                wins,
                losses,
                winRate,
                averageWin,
                averageLoss,
                profitFactor,
                expectancy,
                averageR,
                Prices.money(largestWin),
                Prices.money(largestLoss),
                maxConsecutiveWins,
                maxConsecutiveLosses,
                Prices.money(drawdown.amount()),
                drawdown.percent(),
                sharpe,
                Prices.money(fees),
                trades,
                equityCurve);
    }

    /** Largest peak to trough decline of the equity curve. */
    public static Drawdown maxDrawdown(List<EquityPoint> equityCurve) {
        BigDecimal peak = null;
        BigDecimal maxAmount = BigDecimal.ZERO;
        BigDecimal maxPercent = BigDecimal.ZERO;
        for (EquityPoint point : equityCurve) {
            if (peak == null || point.equity().compareTo(peak) > 0) {
                peak = point.equity();
            }
            BigDecimal drop = peak.subtract(point.equity());
            if (drop.compareTo(maxAmount) > 0) {
                maxAmount = drop;
                maxPercent = peak.signum() == 0 ? BigDecimal.ZERO
                        : Prices.divide(drop, peak).multiply(BigDecimal.valueOf(100)).setScale(2, Prices.ROUNDING);
            }
        }
        return new Drawdown(maxAmount, maxPercent);
    }

    /**
     * Sharpe ratio of the per-step equity returns, assuming a zero risk free rate and without
     * annualisation. With fewer than two returns the ratio is not meaningful and {@code null}
     * is returned instead of a fabricated number.
     */
    public static BigDecimal sharpeRatio(List<EquityPoint> equityCurve) {
        if (equityCurve.size() < 3) {
            return null;
        }
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        BigDecimal[] returns = new BigDecimal[equityCurve.size() - 1];
        for (int i = 1; i < equityCurve.size(); i++) {
            BigDecimal previous = equityCurve.get(i - 1).equity();
            if (previous.signum() == 0) {
                returns[i - 1] = BigDecimal.ZERO;
                continue;
            }
            BigDecimal r = Prices.divide(equityCurve.get(i).equity().subtract(previous), previous);
            returns[i - 1] = r;
            sum = sum.add(r);
            count++;
        }
        if (count == 0) {
            return null;
        }
        BigDecimal mean = Prices.divide(sum, BigDecimal.valueOf(returns.length));
        BigDecimal variance = BigDecimal.ZERO;
        for (BigDecimal r : returns) {
            BigDecimal diff = r.subtract(mean);
            variance = variance.add(diff.multiply(diff));
        }
        variance = Prices.divide(variance, BigDecimal.valueOf(returns.length));
        BigDecimal stdDev = Indicators.sqrt(variance);
        if (stdDev.signum() == 0) {
            return null;
        }
        return Prices.divide(mean, stdDev).setScale(2, Prices.ROUNDING);
    }

    /** Maximum drawdown in money and in percent. */
    public record Drawdown(BigDecimal amount, BigDecimal percent) {
    }
}
