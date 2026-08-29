package com.tradingcockpit.domain.broker;

import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;

/**
 * Pure financial mathematics of the simulation: fill prices, fees, profit and loss and the
 * R multiple. Shared by the paper broker and the backtesting engine so that a backtested
 * trade and a paper trade are priced by exactly the same code.
 */
public final class ExecutionModel {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private ExecutionModel() {
    }

    /**
     * Applies slippage to a reference price. Buys fill slightly higher and sells slightly
     * lower, never the other way around.
     */
    public static BigDecimal fillPrice(OrderSide side, BigDecimal referencePrice, ExecutionSettings settings) {
        BigDecimal factor = Prices.divide(settings.slippagePercent(), HUNDRED);
        BigDecimal adjusted = side == OrderSide.BUY
                ? referencePrice.multiply(BigDecimal.ONE.add(factor))
                : referencePrice.multiply(BigDecimal.ONE.subtract(factor));
        return adjusted.setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
    }

    /** Fee charged for a single execution. */
    public static BigDecimal fee(BigDecimal quantity, BigDecimal price, ExecutionSettings settings) {
        BigDecimal notional = quantity.multiply(price);
        return settings.feePerTrade()
                .add(notional.multiply(Prices.divide(settings.feePercent(), HUNDRED)))
                .setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
    }

    /** Profit or loss of a closed position, net of the fees paid on entry and exit. */
    public static BigDecimal realisedPnl(Side positionSide, BigDecimal entryPrice, BigDecimal exitPrice,
                                         BigDecimal quantity, BigDecimal totalFees) {
        BigDecimal gross = positionSide == Side.LONG
                ? exitPrice.subtract(entryPrice).multiply(quantity)
                : entryPrice.subtract(exitPrice).multiply(quantity);
        return gross.subtract(totalFees).setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
    }

    /** Unrealised profit or loss of an open position at the given mark price. */
    public static BigDecimal unrealisedPnl(Side positionSide, BigDecimal entryPrice, BigDecimal markPrice,
                                           BigDecimal quantity) {
        BigDecimal gross = positionSide == Side.LONG
                ? markPrice.subtract(entryPrice).multiply(quantity)
                : entryPrice.subtract(markPrice).multiply(quantity);
        return gross.setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
    }

    /**
     * R multiple: profit or loss expressed in units of the risk that was planned before the
     * trade. +2R means the trade made twice what was risked; -1R is a textbook stop out.
     */
    public static BigDecimal rMultiple(BigDecimal pnl, BigDecimal plannedRiskAmount) {
        if (plannedRiskAmount == null || plannedRiskAmount.signum() <= 0) {
            return null;
        }
        return Prices.divide(pnl, plannedRiskAmount).setScale(2, Prices.ROUNDING);
    }

    /**
     * Fill price of a bracket (stop loss / take profit) inside a candle.
     *
     * <p>Two realistic effects are modelled:</p>
     * <ul>
     *   <li><b>Gaps.</b> If the candle opens beyond the stop, the stop cannot fill at its
     *       price; the fill happens at the open, which is worse. The same applies to a target
     *       that gaps in the trader's favour.</li>
     *   <li><b>Ambiguity.</b> If stop and target are both touched within the same candle the
     *       stop is assumed to be hit first, because the order of ticks inside the bar is
     *       unknown and a simulation must not assume the favourable case.</li>
     * </ul>
     *
     * @return the fill price, or {@code null} when neither level was touched
     */
    public static BracketExit bracketExit(Side side, BigDecimal stopLoss, BigDecimal takeProfit,
                                          BigDecimal open, BigDecimal high, BigDecimal low) {
        if (side == Side.LONG) {
            if (stopLoss != null && open.compareTo(stopLoss) <= 0) {
                return new BracketExit(open, "STOP_LOSS_GAP");
            }
            if (stopLoss != null && low.compareTo(stopLoss) <= 0) {
                return new BracketExit(stopLoss, "STOP_LOSS");
            }
            if (takeProfit != null && open.compareTo(takeProfit) >= 0) {
                return new BracketExit(open, "TAKE_PROFIT_GAP");
            }
            if (takeProfit != null && high.compareTo(takeProfit) >= 0) {
                return new BracketExit(takeProfit, "TAKE_PROFIT");
            }
        } else {
            if (stopLoss != null && open.compareTo(stopLoss) >= 0) {
                return new BracketExit(open, "STOP_LOSS_GAP");
            }
            if (stopLoss != null && high.compareTo(stopLoss) >= 0) {
                return new BracketExit(stopLoss, "STOP_LOSS");
            }
            if (takeProfit != null && open.compareTo(takeProfit) <= 0) {
                return new BracketExit(open, "TAKE_PROFIT_GAP");
            }
            if (takeProfit != null && low.compareTo(takeProfit) <= 0) {
                return new BracketExit(takeProfit, "TAKE_PROFIT");
            }
        }
        return null;
    }

    /** Fill price and reason of a bracket exit. */
    public record BracketExit(BigDecimal price, String reason) {
    }

}
