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
 * Educational example: trade strong directional momentum with volume confirmation.
 */
public class MomentumStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "momentum";
    }

    @Override
    public String getName() {
        return "Momentum";
    }

    @Override
    public String getDescription() {
        return "Looks for strong relative volume, expanding MACD histogram, price on the correct "
                + "side of VWAP, and RSI confirming directional momentum. Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("Relative Volume", "MACD Histogram", "Previous MACD Histogram", "VWAP", "RSI 14", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN, MarketRegime.HIGH_VOLATILITY);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Relative volume is greater than 1.5",
                "MACD histogram is expanding in the trade direction",
                "Price is above VWAP for longs or below VWAP for shorts",
                "RSI is above 60 for longs or below 40 for shorts");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached",
                "MACD histogram stops expanding in the trade direction",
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
        return List.of("High participation", "Clear directional pressure", "Price respecting VWAP direction");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "Relative volume is not expanding",
                "RSI is already reversing from an extreme",
                "Price is on the wrong side of VWAP for the intended direction");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "Momentum moves can reverse quickly after exhaustion",
                "High volatility can cause slippage around stops",
                "Strong volume can occur near both continuations and reversals");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "How relative volume identifies unusual participation",
                "What MACD histogram expansion means",
                "Why momentum entries must still define risk first");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Volume-backed upside momentum",
                "Relative volume rises above 1.5, price holds above VWAP, RSI moves above 60, "
                        + "and the MACD histogram expands before a long setup is considered.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.close(), i.relativeVolume(), i.macdHistogram(), i.macdHistogramPrevious(), i.vwap(), i.rsi(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        boolean volumeSurge = i.relativeVolume().compareTo(BigDecimal.valueOf(1.5)) > 0;
        boolean bullishMomentum = i.macdHistogram().signum() > 0
                && i.macdHistogram().compareTo(i.macdHistogramPrevious()) > 0
                && i.close().compareTo(i.vwap()) > 0
                && i.rsi().compareTo(BigDecimal.valueOf(60)) > 0;
        boolean bearishMomentum = i.macdHistogram().signum() < 0
                && i.macdHistogram().compareTo(i.macdHistogramPrevious()) < 0
                && i.close().compareTo(i.vwap()) < 0
                && i.rsi().compareTo(BigDecimal.valueOf(40)) < 0;

        if (!volumeSurge) {
            contradicting.add("Relative volume is not greater than 1.5.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        supporting.add("Relative volume is greater than 1.5, showing unusual participation.");

        Side side;
        int strength = 60;
        if (bullishMomentum) {
            side = Side.LONG;
            supporting.add("MACD histogram is positive and expanding upward.");
            supporting.add("Price is above VWAP and RSI is above 60.");
            strength += 15;
        } else if (bearishMomentum) {
            side = Side.SHORT;
            supporting.add("MACD histogram is negative and expanding downward.");
            supporting.add("Price is below VWAP and RSI is below 40.");
            strength += 15;
        } else {
            contradicting.add("MACD, VWAP, and RSI are not aligned in one momentum direction.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
