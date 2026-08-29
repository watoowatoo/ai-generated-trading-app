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
 * Educational example: fade an extreme move back toward the Bollinger middle band.
 */
public class MeanReversionStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "mean-reversion";
    }

    @Override
    public String getName() {
        return "Mean Reversion";
    }

    @Override
    public String getDescription() {
        return "Looks for price closing outside the Bollinger bands with RSI at an extreme, "
                + "anticipating a possible move back toward the middle band. Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("Bollinger Bands", "RSI 14", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.SIDEWAYS, MarketRegime.LOW_VOLATILITY);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Close below the lower Bollinger band with RSI below 30 for a long",
                "Close above the upper Bollinger band with RSI above 70 for a short",
                "Market is range bound or low volatility rather than strongly trending");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached near the Bollinger middle band",
                "Price continues outside the band instead of reverting",
                "End of the trading session (day trading closes positions the same day)");
    }

    @Override
    public String getStopLossMethodology() {
        return "1.0 x ATR(14) away from the entry price because failed mean reversion should be cut quickly.";
    }

    @Override
    public String getTakeProfitMethodology() {
        return "1.5 x the risk per unit, intended to approximate a move back toward the Bollinger middle band.";
    }

    @Override
    public List<String> getPreferredMarketConditions() {
        return List.of("Sideways range", "Low volatility", "Clear Bollinger band extremes without trend acceleration");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "Strong trends: this strategy is unsuitable when price is persistently walking the band",
                "Major news releases or momentum breakouts",
                "Bands are expanding rapidly in the direction of the move");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "Oversold can become more oversold and overbought can become more overbought",
                "Mean reversion has lower reward targets and must control losses quickly",
                "Strong trends are especially dangerous for counter-trend entries");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "How Bollinger bands identify relative extremes",
                "Why RSI extremes are not automatic reversal signals",
                "Why mean reversion is usually avoided in strong trends");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "Lower band fade in a range",
                "In a sideways market, price closes below the lower Bollinger band while RSI is below 30. "
                        + "A long setup targets a possible move back toward the middle band.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    protected BigDecimal targetRiskMultiple() {
        // Mean reversion aims for a move back toward the Bollinger middle band, so the target is closer.
        return BigDecimal.valueOf(1.5);
    }

    @Override
    protected BigDecimal stopAtrMultiple() {
        return BigDecimal.valueOf(1.0);
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.close(), i.bollingerUpper(), i.bollingerMiddle(), i.bollingerLower(), i.rsi(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        boolean oversold = i.close().compareTo(i.bollingerLower()) < 0
                && i.rsi().compareTo(BigDecimal.valueOf(30)) < 0;
        boolean overbought = i.close().compareTo(i.bollingerUpper()) > 0
                && i.rsi().compareTo(BigDecimal.valueOf(70)) > 0;

        Side side;
        int strength = 60;
        if (oversold) {
            side = Side.LONG;
            supporting.add("Close is below the lower Bollinger band.");
            supporting.add("RSI is below 30, showing an oversold extreme.");
        } else if (overbought) {
            side = Side.SHORT;
            supporting.add("Close is above the upper Bollinger band.");
            supporting.add("RSI is above 70, showing an overbought extreme.");
        } else {
            contradicting.add("Price and RSI are not both at a Bollinger band extreme.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        if (context.regime() == MarketRegime.TRENDING_UP || context.regime() == MarketRegime.TRENDING_DOWN) {
            contradicting.add("Current market regime is trending, which is dangerous for mean reversion.");
            strength -= 20;
        } else {
            supporting.add("The current regime is not a strong trend, which better fits mean reversion.");
            strength += 10;
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
