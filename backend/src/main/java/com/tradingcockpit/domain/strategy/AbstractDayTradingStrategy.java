package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared signal construction for the bundled educational day-trading strategies.
 *
 * <p>Stops are always volatility based (a multiple of ATR) so the stop distance adapts to the
 * instrument instead of using an arbitrary fixed number of cents, and the take profit is a
 * multiple of the risk. Both are derived from the same risk unit, which makes the
 * risk/reward ratio of a generated signal explicit and reproducible.</p>
 */
public abstract class AbstractDayTradingStrategy implements TradingStrategy {

    /** Signals below this risk/reward ratio are not published at all. */
    protected static final BigDecimal MINIMUM_RISK_REWARD = BigDecimal.valueOf(1.0);

    protected BigDecimal stopAtrMultiple() {
        return BigDecimal.valueOf(1.5);
    }

    protected BigDecimal targetRiskMultiple() {
        return BigDecimal.valueOf(2.0);
    }

    /** Half width of the entry zone, expressed as a fraction of ATR. */
    protected BigDecimal entryZoneAtrFraction() {
        return BigDecimal.valueOf(0.15);
    }

    @Override
    public Optional<TradingSignal> generateSignal(MarketContext context) {
        StrategyEvaluation evaluation = evaluate(context);
        if (!evaluation.hasSetup()) {
            return Optional.empty();
        }
        IndicatorSnapshot indicators = context.indicators();
        BigDecimal atr = indicators.atr();
        if (atr == null || atr.signum() <= 0) {
            // Without a volatility estimate we cannot place a meaningful stop, so we refuse
            // to produce a signal rather than inventing one.
            return Optional.empty();
        }

        Side side = evaluation.candidateSide();
        BigDecimal entry = context.lastPrice();
        BigDecimal riskPerUnit = atr.multiply(stopAtrMultiple()).setScale(Prices.SCALE, Prices.ROUNDING);
        BigDecimal stop = side == Side.LONG ? entry.subtract(riskPerUnit) : entry.add(riskPerUnit);
        if (stop.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal reward = riskPerUnit.multiply(targetRiskMultiple());
        BigDecimal target = side == Side.LONG ? entry.add(reward) : entry.subtract(reward);
        if (target.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal riskReward = TradingSignal.riskReward(side, entry, stop, target);
        if (riskReward.compareTo(MINIMUM_RISK_REWARD) < 0) {
            return Optional.empty();
        }

        BigDecimal zone = atr.multiply(entryZoneAtrFraction());
        List<String> contradicting = new ArrayList<>(evaluation.contradictingConditions());
        int strength = adjustStrength(evaluation.baseStrength(), context, contradicting);

        TradingSignal signal = new TradingSignal(
                context.symbol(),
                context.timeframe(),
                side,
                getId(),
                getName(),
                context.timestamp(),
                Prices.money(entry.subtract(zone)),
                Prices.money(entry.add(zone)),
                Prices.money(entry),
                Prices.money(stop),
                Prices.money(target),
                riskReward,
                strength,
                context.regime(),
                evaluation.supportingConditions(),
                contradicting,
                buildExplanation(context, evaluation, side),
                context.dataQuality()
        );
        return Optional.of(signal);
    }

    /**
     * Adjusts the raw strength for context that is independent of the strategy rules:
     * regime fit and participation (relative volume). Any penalty is also reported as a
     * contradicting condition so the score stays explainable.
     */
    protected int adjustStrength(int baseStrength, MarketContext context, List<String> contradicting) {
        int strength = baseStrength;
        MarketRegime regime = context.regime();
        if (!getSuitableRegimes().contains(regime)) {
            strength -= 20;
            contradicting.add("Current market regime (" + regime + ") is not one this strategy is designed for.");
        }
        BigDecimal relativeVolume = context.indicators().relativeVolume();
        if (relativeVolume != null && relativeVolume.compareTo(BigDecimal.valueOf(0.7)) < 0) {
            strength -= 10;
            contradicting.add("Relative volume is below 0.7, participation is thin.");
        }
        if (context.regime() == MarketRegime.UNKNOWN) {
            strength -= 10;
        }
        return Math.max(0, Math.min(100, strength));
    }

    @Override
    public String explainSignal(MarketContext context) {
        StrategyEvaluation evaluation = evaluate(context);
        return buildExplanation(context, evaluation, evaluation.candidateSide());
    }

    protected String buildExplanation(MarketContext context, StrategyEvaluation evaluation, Side side) {
        StringBuilder sb = new StringBuilder();
        if (side == null) {
            sb.append(getName()).append(": no valid setup on ")
                    .append(context.symbol()).append(" right now.");
        } else {
            sb.append("Potential ").append(side).append(" setup on ").append(context.symbol())
                    .append(" (").append(context.timeframe()).append(") using ").append(getName()).append('.');
        }
        sb.append(System.lineSeparator()).append("Market regime: ").append(context.regime())
                .append(" - ").append(MarketRegimeDetector.explain(context.regime()));
        if (!evaluation.supportingConditions().isEmpty()) {
            sb.append(System.lineSeparator()).append("Supporting conditions:");
            evaluation.supportingConditions()
                    .forEach(c -> sb.append(System.lineSeparator()).append(" - ").append(c));
        }
        if (!evaluation.contradictingConditions().isEmpty()) {
            sb.append(System.lineSeparator()).append("Contradicting conditions:");
            evaluation.contradictingConditions()
                    .forEach(c -> sb.append(System.lineSeparator()).append(" - ").append(c));
        }
        sb.append(System.lineSeparator()).append(TradingSignal.DISCLAIMER);
        return sb.toString();
    }

    /** True when every value passed in is available. */
    protected static boolean available(BigDecimal... values) {
        for (BigDecimal value : values) {
            if (value == null) {
                return false;
            }
        }
        return true;
    }
}
