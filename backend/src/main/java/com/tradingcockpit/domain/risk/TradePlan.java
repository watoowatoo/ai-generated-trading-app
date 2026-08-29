package com.tradingcockpit.domain.risk;

import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;
import java.util.List;

/**
 * A fully specified, mathematically valid trade plan.
 *
 * <p>Every number a beginner needs before clicking a button is present: what is risked, how
 * large the position is, how much can be lost in the worst modelled case and what the reward
 * would be if the target is reached.</p>
 *
 * @param riskAmount         money at risk according to the account size and risk percentage
 * @param riskPerUnit        distance between entry and stop after slippage, per unit
 * @param positionSize       number of units to trade
 * @param positionValue      position size multiplied by the effective entry price
 * @param requiredCapital    cash needed to open the position without leverage
 * @param maximumLoss        worst case loss if the stop is hit, including fees and slippage
 * @param potentialProfit    profit if the target is reached, including fees and slippage
 * @param riskRewardRatio    potential profit divided by maximum loss
 * @param estimatedFees      total fees for entry and exit
 * @param slippageCost       modelled cost of slippage for entry and exit
 * @param sufficientCapital  whether the account can fund the position
 * @param warnings           non blocking warnings the UI must display
 */
public record TradePlan(
        Side side,
        BigDecimal accountBalance,
        BigDecimal riskPercent,
        BigDecimal entryPrice,
        BigDecimal effectiveEntryPrice,
        BigDecimal stopLoss,
        BigDecimal takeProfit,
        BigDecimal riskAmount,
        BigDecimal riskPerUnit,
        BigDecimal positionSize,
        BigDecimal positionValue,
        BigDecimal requiredCapital,
        BigDecimal maximumLoss,
        BigDecimal potentialProfit,
        BigDecimal riskRewardRatio,
        BigDecimal estimatedFees,
        BigDecimal slippageCost,
        boolean sufficientCapital,
        List<String> warnings
) {
    public TradePlan {
        warnings = List.copyOf(warnings);
    }
}
