package com.tradingcockpit.domain.risk;

import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;

/**
 * Input of a position sizing calculation.
 *
 * @param accountBalance  account equity available for trading
 * @param maxRiskPercent  percentage of the account the user is willing to lose on this trade
 * @param side            LONG or SHORT
 * @param entryPrice      planned entry price
 * @param stopLoss        price at which the idea is proven wrong
 * @param takeProfit      planned target price
 * @param feePerTrade     fixed fee charged per execution (entry and exit are charged separately)
 * @param feePercent      variable fee as a percentage of the traded notional, per execution
 * @param slippagePercent expected slippage per execution, in percent of price
 * @param allowFractional whether fractional units may be traded
 */
public record TradePlanRequest(
        BigDecimal accountBalance,
        BigDecimal maxRiskPercent,
        Side side,
        BigDecimal entryPrice,
        BigDecimal stopLoss,
        BigDecimal takeProfit,
        BigDecimal feePerTrade,
        BigDecimal feePercent,
        BigDecimal slippagePercent,
        boolean allowFractional
) {
    public TradePlanRequest {
        feePerTrade = feePerTrade == null ? BigDecimal.ZERO : feePerTrade;
        feePercent = feePercent == null ? BigDecimal.ZERO : feePercent;
        slippagePercent = slippagePercent == null ? BigDecimal.ZERO : slippagePercent;
    }
}
