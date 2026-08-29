package com.tradingcockpit.domain.strategy.impl;

import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.domain.strategy.AbstractDayTradingStrategy;
import com.tradingcockpit.domain.strategy.ExampleTrade;
import com.tradingcockpit.domain.strategy.IndicatorSnapshot;
import com.tradingcockpit.domain.strategy.MarketContext;
import com.tradingcockpit.domain.strategy.StrategyEvaluation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Educational example: trade in the direction of an established intraday trend.
 */
public class TrendFollowingStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "trend-following";
    }

    @Override
    public String getName() {
        return "Trend Following";
    }

    @Override
    public String getDescription() {
        return "Looks for an established intraday trend (fast EMA above slow EMA, price on the "
                + "same side of the 50 period average) and joins it after momentum confirms. "
                + "Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("EMA 9", "EMA 21", "SMA 50", "MACD", "RSI 14", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Fast EMA above slow EMA for a long (below for a short)",
                "Price on the trend side of the 50 period average",
                "MACD histogram confirming the direction",
                "RSI not already at an extreme (above 78 for longs, below 22 for shorts)");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached",
                "Fast EMA crosses back through the slow EMA",
                "End of the trading session (day trading closes positions the same day)");
    }

    @Override
    public String getStopLossMethodology() {
        return "1.5 x ATR(14) away from the entry price, so the stop adapts to current volatility.";
    }

    @Override
    public String getTakeProfitMethodology() {
        return "2 x the risk per unit, giving a planned risk/reward ratio of 2.0 before fees and slippage.";
    }

    @Override
    public List<String> getPreferredMarketConditions() {
        return List.of("Clear directional trend", "Healthy relative volume", "Normal volatility");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "The market is range bound: trend entries are repeatedly stopped out",
                "Volatility is extreme, for example around major news releases",
                "Relative volume is very low and moves are erratic");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "Trends reverse without warning; the stop is what limits the loss",
                "Chasing an extended move increases the distance to the stop",
                "Trend following typically has a lower win rate with larger winners");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "What a moving average measures and why it lags",
                "How ATR based stops adapt to volatility",
                "Why risk/reward matters more than win rate");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Trend continuation after a shallow pause",
                "Price trends up, pauses without breaking the slow EMA, then MACD turns positive again "
                        + "and the entry is taken with an ATR based stop below the pause.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.emaFast(), i.emaSlow(), i.sma50(), i.macdHistogram(), i.rsi(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        boolean bullishStack = i.emaFast().compareTo(i.emaSlow()) > 0 && i.close().compareTo(i.sma50()) > 0;
        boolean bearishStack = i.emaFast().compareTo(i.emaSlow()) < 0 && i.close().compareTo(i.sma50()) < 0;
        Side side = null;
        int strength = 45;

        if (bullishStack) {
            side = Side.LONG;
            supporting.add("Fast EMA is above the slow EMA and price is above the 50 period average.");
            if (i.macdHistogram().signum() > 0) {
                supporting.add("MACD histogram is positive, momentum agrees with the trend.");
                strength += 15;
            } else {
                contradicting.add("MACD histogram is not positive yet.");
                strength -= 10;
            }
            if (i.rsi().compareTo(BigDecimal.valueOf(78)) > 0) {
                contradicting.add("RSI above 78: the move is already extended.");
                strength -= 15;
            }
        } else if (bearishStack) {
            side = Side.SHORT;
            supporting.add("Fast EMA is below the slow EMA and price is below the 50 period average.");
            if (i.macdHistogram().signum() < 0) {
                supporting.add("MACD histogram is negative, momentum agrees with the trend.");
                strength += 15;
            } else {
                contradicting.add("MACD histogram is not negative yet.");
                strength -= 10;
            }
            if (i.rsi().compareTo(BigDecimal.valueOf(22)) < 0) {
                contradicting.add("RSI below 22: the move is already extended.");
                strength -= 15;
            }
        } else {
            contradicting.add("Moving averages and price are not aligned in one direction.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        if (i.relativeVolume() != null && i.relativeVolume().compareTo(BigDecimal.ONE) >= 0) {
            supporting.add("Relative volume is at or above average.");
            strength += 10;
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
