package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.DataQuality;
import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.domain.model.Timeframe;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * A potential trade setup detected by a strategy.
 *
 * <p>A signal is never a prediction and never a promise. {@link #strength()} is a rule based
 * score between 0 and 100 describing how many of the strategy's conditions currently line up.
 * It is explicitly <em>not</em> a probability of profit, which is what {@link #DISCLAIMER}
 * states wherever the signal is displayed.</p>
 */
public record TradingSignal(
        String symbol,
        Timeframe timeframe,
        Side side,
        String strategyId,
        String strategyName,
        Instant generatedAt,
        BigDecimal entryZoneLow,
        BigDecimal entryZoneHigh,
        BigDecimal suggestedEntry,
        BigDecimal stopLoss,
        BigDecimal takeProfit,
        BigDecimal riskRewardRatio,
        int strength,
        MarketRegime regime,
        List<String> supportingConditions,
        List<String> contradictingConditions,
        String explanation,
        DataQuality dataQuality
) {

    public static final String DISCLAIMER =
            "Educational signal only. Signal strength is a rule based score, not a calibrated "
                    + "probability of profit. No setup guarantees a profitable trade.";

    public TradingSignal {
        if (strength < 0 || strength > 100) {
            throw new IllegalArgumentException("strength must be between 0 and 100");
        }
        supportingConditions = List.copyOf(supportingConditions);
        contradictingConditions = List.copyOf(contradictingConditions);
    }

    /** Label deliberately phrased as a possibility, never as a guaranteed winner. */
    public String label() {
        return "Potential " + side + " setup";
    }

    public BigDecimal riskPerUnit() {
        return side == Side.LONG
                ? suggestedEntry.subtract(stopLoss)
                : stopLoss.subtract(suggestedEntry);
    }

    public BigDecimal rewardPerUnit() {
        return side == Side.LONG
                ? takeProfit.subtract(suggestedEntry)
                : suggestedEntry.subtract(takeProfit);
    }

    public String disclaimer() {
        return DISCLAIMER;
    }

    public static BigDecimal riskReward(Side side, BigDecimal entry, BigDecimal stop, BigDecimal target) {
        BigDecimal risk = side == Side.LONG ? entry.subtract(stop) : stop.subtract(entry);
        BigDecimal reward = side == Side.LONG ? target.subtract(entry) : entry.subtract(target);
        if (risk.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return Prices.divide(reward, risk).setScale(2, Prices.ROUNDING);
    }
}
