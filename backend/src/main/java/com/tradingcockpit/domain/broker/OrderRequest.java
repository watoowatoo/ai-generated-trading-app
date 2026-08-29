package com.tradingcockpit.domain.broker;

import com.tradingcockpit.domain.model.OrderType;

import java.math.BigDecimal;

/**
 * Request to place a (simulated) order.
 *
 * <p>A strategy, a stop loss and a written reason are mandatory. This is a deliberate
 * beginner safeguard: it makes impulsive, unplanned orders impossible.</p>
 */
public record OrderRequest(
        String symbol,
        OrderSide side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal limitPrice,
        BigDecimal stopPrice,
        BigDecimal stopLoss,
        BigDecimal takeProfit,
        String strategyId,
        String reason
) {
}
