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
 * Educational example: enter with an established trend after a temporary counter-move.
 */
public class PullbackStrategy extends AbstractDayTradingStrategy {

    @Override
    public String getId() {
        return "pullback";
    }

    @Override
    public String getName() {
        return "Pullback";
    }

    @Override
    public String getDescription() {
        return "Looks for an established trend by EMA alignment and the 50 period average, then "
                + "waits for RSI to recover from a temporary counter-move. Educational example only.";
    }

    @Override
    public List<String> getRequiredIndicators() {
        return List.of("EMA 9", "EMA 21", "SMA 50", "RSI 14", "Previous RSI 14", "ATR 14");
    }

    @Override
    public Set<MarketRegime> getSuitableRegimes() {
        return Set.of(MarketRegime.TRENDING_UP, MarketRegime.TRENDING_DOWN);
    }

    @Override
    public List<String> getEntryConditions() {
        return List.of(
                "Fast EMA above slow EMA and price above SMA 50 for a long",
                "Fast EMA below slow EMA and price below SMA 50 for a short",
                "RSI dipped toward 45 for longs or 55 for shorts",
                "RSI is turning back in the trend direction");
    }

    @Override
    public List<String> getExitConditions() {
        return List.of(
                "Stop loss hit",
                "Take profit reached",
                "RSI turns back against the trade after entry",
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
        return List.of("Established directional trend", "Controlled counter-move", "RSI recovering with the trend");
    }

    @Override
    public List<String> getAvoidWhen() {
        return List.of(
                "Price breaks the 50 period average against the trend",
                "RSI keeps moving against the trend instead of turning",
                "The pullback becomes a sharp reversal candle on heavy volume");
    }

    @Override
    public List<String> getRiskConsiderations() {
        return List.of(
                "A pullback can become a trend reversal",
                "Waiting for RSI to turn can still create late entries",
                "Strong trends can have deeper pullbacks than expected");
    }

    @Override
    public List<String> getLearnBeforeUsing() {
        return List.of(
                "How EMA alignment defines trend direction",
                "How RSI can show a temporary counter-move",
                "Why trend pullbacks still need predefined stops");
    }

    @Override
    public List<ExampleTrade> getExampleTrades() {
        return List.of(new ExampleTrade(
                "RSI recovery in an uptrend",
                "Price remains above the 50 period average while fast EMA stays above slow EMA. RSI "
                        + "dips toward 45, then turns higher before a long setup is considered.",
                "Illustration only. Real outcomes vary and losing trades are normal."));
    }

    @Override
    public StrategyEvaluation evaluate(MarketContext context) {
        IndicatorSnapshot i = context.indicators();
        List<String> supporting = new ArrayList<>();
        List<String> contradicting = new ArrayList<>();
        if (!available(i.close(), i.emaFast(), i.emaSlow(), i.sma50(), i.rsi(), i.rsiPrevious(), i.atr())) {
            contradicting.add("Not enough history to evaluate this strategy.");
            return StrategyEvaluation.noSetup(contradicting);
        }

        boolean uptrend = i.emaFast().compareTo(i.emaSlow()) > 0 && i.close().compareTo(i.sma50()) > 0;
        boolean downtrend = i.emaFast().compareTo(i.emaSlow()) < 0 && i.close().compareTo(i.sma50()) < 0;
        boolean longRsiTurn = i.rsiPrevious().compareTo(BigDecimal.valueOf(45)) <= 0
                && i.rsi().compareTo(i.rsiPrevious()) > 0;
        boolean shortRsiTurn = i.rsiPrevious().compareTo(BigDecimal.valueOf(55)) >= 0
                && i.rsi().compareTo(i.rsiPrevious()) < 0;

        Side side;
        int strength = 55;
        if (uptrend) {
            side = Side.LONG;
            supporting.add("Fast EMA is above slow EMA and price is above the 50 period average.");
            if (longRsiTurn) {
                supporting.add("RSI dipped toward 45 and is turning higher with the uptrend.");
                strength += 20;
            } else {
                contradicting.add("RSI has not turned higher from a pullback area near 45.");
                return StrategyEvaluation.noSetup(contradicting);
            }
        } else if (downtrend) {
            side = Side.SHORT;
            supporting.add("Fast EMA is below slow EMA and price is below the 50 period average.");
            if (shortRsiTurn) {
                supporting.add("RSI pushed toward 55 and is turning lower with the downtrend.");
                strength += 20;
            } else {
                contradicting.add("RSI has not turned lower from a pullback area near 55.");
                return StrategyEvaluation.noSetup(contradicting);
            }
        } else {
            contradicting.add("EMA alignment and price versus SMA 50 do not show an established trend.");
            return StrategyEvaluation.noSetup(contradicting);
        }
        return new StrategyEvaluation(side, supporting, contradicting, strength);
    }
}
