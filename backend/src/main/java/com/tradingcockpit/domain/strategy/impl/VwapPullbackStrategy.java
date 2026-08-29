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
 * Educational example: join an intraday trend when price pulls back toward session VWAP.
 */
public class VwapPullbackStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "vwap-pullback";
    }

    @Override
    public String getName() {
        return "VWAP Pullback";
    }

    @Override
    public String getDescription() {
        return "Looks for price to remain on the trend side of session VWAP while pulling back "
                + "to within half an ATR of VWAP with at least average relative volume. "
                + "Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("EMA 9", "EMA 21", "VWAP", "Relative Volume", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Short-term trend is up and price is above VWAP for a long",
                "Short-term trend is down and price is below VWAP for a short",
                "Price is within 0.5 x ATR of VWAP",
                "Relative volume is at least 1.0");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached",
                "Price closes back through VWAP against the trade",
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
        return List.of("Orderly intraday trend", "VWAP respected as a reference level", "Average or better volume");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "Price is chopping through VWAP repeatedly",
                "Relative volume is below average",
                "The pullback is far beyond VWAP and may be a reversal instead");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "A VWAP pullback can turn into a full trend reversal",
                "Crowded VWAP entries can fail quickly if liquidity disappears",
                "Average volume does not prevent losing trades");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "How session VWAP is calculated",
                "Why VWAP can act as an intraday reference level",
                "How ATR helps define whether a pullback is nearby or stretched");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Trend pullback into VWAP",
                "Price trends above VWAP, drifts back to within half an ATR of VWAP, and relative "
                        + "volume stays at or above average before a long setup is considered.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.close(), i.emaFast(), i.emaSlow(), i.vwap(), i.relativeVolume(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        BigDecimal maxDistance = i.atr().multiply(BigDecimal.valueOf(0.5));
        boolean nearVwap = i.close().subtract(i.vwap()).abs().compareTo(maxDistance) <= 0;
        boolean enoughVolume = i.relativeVolume().compareTo(BigDecimal.ONE) >= 0;
        boolean bullishTrend = i.emaFast().compareTo(i.emaSlow()) > 0 && i.close().compareTo(i.vwap()) > 0;
        boolean bearishTrend = i.emaFast().compareTo(i.emaSlow()) < 0 && i.close().compareTo(i.vwap()) < 0;

        Side side;
        int strength = 50;
        if (bullishTrend) {
            side = Side.LONG;
            supporting.add("Fast EMA is above slow EMA and price is above session VWAP.");
        } else if (bearishTrend) {
            side = Side.SHORT;
            supporting.add("Fast EMA is below slow EMA and price is below session VWAP.");
        } else {
            contradicting.add("Price is not on the same side of VWAP as the short-term trend.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        if (nearVwap) {
            supporting.add("Price is within 0.5 x ATR of VWAP, so the pullback is nearby.");
            strength += 15;
        } else {
            contradicting.add("Price is not close enough to VWAP for this pullback setup.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        if (enoughVolume) {
            supporting.add("Relative volume is at least 1.0, showing average or better participation.");
            strength += 10;
        } else {
            contradicting.add("Relative volume is below 1.0, so participation is too light.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
