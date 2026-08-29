package com.tradingcockpit.domain.strategy.impl;

import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.domain.strategy.AbstractDayTradingStrategy;
import com.tradingcockpit.domain.strategy.ExampleTrade;
import com.tradingcockpit.domain.strategy.IndicatorSnapshot;
import com.tradingcockpit.domain.strategy.MarketContext;
import com.tradingcockpit.domain.strategy.StrategyEvaluation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Educational example: trade a fresh fast EMA crossover on the just-closed bar.
 */
public class MovingAverageCrossoverStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "ma-crossover";
    }

    @Override
    public String getName() {
        return "Moving Average Crossover";
    }

    @Override
    public String getDescription() {
        return "Looks for the fast EMA to cross the slow EMA on the just-closed bar, "
                + "using the previous bar to avoid treating an old cross as new. "
                + "Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("EMA 9", "EMA 21", "Previous EMA 9", "Previous EMA 21", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN, MarketRegime.SIDEWAYS);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Fast EMA crosses above the slow EMA for a long",
                "Fast EMA crosses below the slow EMA for a short",
                "The cross happened on the just-closed candle, not several candles ago");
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
        return List.of("Fresh change in short-term direction", "Clean candles around the cross", "Normal spreads");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "The moving averages are flat and repeatedly crossing each other",
                "The signal appears after a large extended candle",
                "News-driven volatility makes the cross unreliable");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "Crossover signals can whipsaw in choppy markets",
                "Moving averages lag price, so the entry can be late",
                "ATR stops still allow losing trades when the cross fails");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "Why moving averages lag price",
                "How to identify a fresh crossover",
                "Why sideways markets create false crossover signals");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Fresh bullish EMA cross",
                "The previous candle had the fast EMA below the slow EMA, and the just-closed candle "
                        + "puts the fast EMA above the slow EMA. A long entry is planned with an ATR based stop.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.emaFastPrevious(), i.emaSlowPrevious(), i.emaFast(), i.emaSlow(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        boolean bullishCross = i.emaFastPrevious().compareTo(i.emaSlowPrevious()) <= 0
                && i.emaFast().compareTo(i.emaSlow()) > 0;
        boolean bearishCross = i.emaFastPrevious().compareTo(i.emaSlowPrevious()) >= 0
                && i.emaFast().compareTo(i.emaSlow()) < 0;

        Side side;
        int strength = 55;
        if (bullishCross) {
            side = Side.LONG;
            supporting.add("Fast EMA has just crossed above the slow EMA.");
            supporting.add("The previous bar confirms this is a fresh bullish cross.");
        } else if (bearishCross) {
            side = Side.SHORT;
            supporting.add("Fast EMA has just crossed below the slow EMA.");
            supporting.add("The previous bar confirms this is a fresh bearish cross.");
        } else {
            contradicting.add("There is no fresh EMA crossover on the just-closed bar.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        if (i.relativeVolume() != null && i.relativeVolume().compareTo(java.math.BigDecimal.ONE) >= 0) {
            supporting.add("Relative volume is at or above average.");
            strength += 10;
        } else if (i.relativeVolume() != null) {
            contradicting.add("Relative volume is below average, so the cross has less participation.");
            strength -= 5;
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
