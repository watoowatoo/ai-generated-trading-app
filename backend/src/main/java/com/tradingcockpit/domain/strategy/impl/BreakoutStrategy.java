package com.tradingcockpit.domain.strategy.impl;

import com.tradingcockpit.domain.model.CandleSeries;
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
 * Educational example: trade a close beyond the previous 20 completed candles.
 */
public class BreakoutStrategy extends AbstractDayTradingStrategy {

    private static final int LOOKBACK = 20;

    @Override
    public String getId() {
        return "breakout";
    }

    @Override
    public String getName() {
        return "Breakout";
    }

    @Override
    public String getDescription() {
        return "Looks for a close above the previous 20-candle high or below the previous "
                + "20-candle low, confirmed by volume expansion and possible Bollinger band compression. "
                + "Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("Relative Volume", "Bollinger Bands", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.LOW_VOLATILITY, MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Close breaks above the highest high of the previous 20 completed candles for a long",
                "Close breaks below the lowest low of the previous 20 completed candles for a short",
                "Relative volume is at least 1.5 to confirm expansion",
                "Bollinger bands show squeeze or compression before expansion");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached",
                "Price closes back inside the prior 20-candle range",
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
        return List.of("Tight range before the break", "Bollinger band squeeze or compression", "Clear volume expansion");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "Breakout candle has weak relative volume",
                "Price is breaking out directly into obvious nearby support or resistance",
                "The move is caused by a sudden news spike with wide spreads");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "Breakouts can fail and snap back into the prior range",
                "Entering far from the breakout level can increase stop distance",
                "Volume expansion confirms interest but does not prevent losing trades");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "How to define a completed-candle high or low without look-ahead bias",
                "Why relative volume matters on breakouts",
                "What Bollinger band squeeze or compression means");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Range break after compression",
                "After a quiet 20-candle range and narrow Bollinger bands, price closes above the "
                        + "previous range high while relative volume rises above 1.5.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.close(), i.relativeVolume(), i.bollingerUpper(), i.bollingerMiddle(), i.bollingerLower(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        CandleSeries series = context.series();
        if (series.size() <= LOOKBACK) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        BigDecimal previousHigh = null;
        BigDecimal previousLow = null;
        int last = series.size() - 1;
        for (int idx = last - LOOKBACK; idx < last; idx++) {
            previousHigh = previousHigh == null ? series.get(idx).high() : previousHigh.max(series.get(idx).high());
            previousLow = previousLow == null ? series.get(idx).low() : previousLow.min(series.get(idx).low());
        }

        boolean breaksHigh = i.close().compareTo(previousHigh) > 0;
        boolean breaksLow = i.close().compareTo(previousLow) < 0;
        boolean volumeExpansion = i.relativeVolume().compareTo(BigDecimal.valueOf(1.5)) >= 0;
        BigDecimal bandWidth = i.bollingerUpper().subtract(i.bollingerLower());
        boolean compressed = bandWidth.compareTo(i.atr().multiply(BigDecimal.valueOf(4))) <= 0;

        Side side;
        int strength = 50;
        if (breaksHigh) {
            side = Side.LONG;
            supporting.add("Close broke above the highest high of the previous 20 completed candles.");
        } else if (breaksLow) {
            side = Side.SHORT;
            supporting.add("Close broke below the lowest low of the previous 20 completed candles.");
        } else {
            contradicting.add("Close has not broken the previous 20-candle high or low.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        if (volumeExpansion) {
            supporting.add("Relative volume is at least 1.5, confirming expansion.");
            strength += 20;
        } else {
            contradicting.add("Relative volume is below 1.5, so the breakout lacks expansion confirmation.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        if (compressed) {
            supporting.add("Bollinger bands are relatively compressed, which can precede a breakout.");
            strength += 10;
        } else {
            contradicting.add("Bollinger bands are not especially compressed, so the squeeze evidence is weaker.");
            strength -= 5;
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
