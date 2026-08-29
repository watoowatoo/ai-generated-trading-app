package com.tradingcockpit.domain.broker;

import java.math.BigDecimal;

/**
 * Cost model of the simulation. Fees and slippage are always applied; a simulation without
 * costs would systematically overstate results.
 *
 * @param feePerTrade     fixed fee per execution
 * @param feePercent      fee as a percentage of the executed notional
 * @param slippagePercent slippage as a percentage of the price, always against the trader
 */
public record ExecutionSettings(BigDecimal feePerTrade, BigDecimal feePercent, BigDecimal slippagePercent) {

    public static ExecutionSettings defaults() {
        return new ExecutionSettings(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.valueOf(0.05));
    }

    public ExecutionSettings {
        feePerTrade = feePerTrade == null ? BigDecimal.ZERO : feePerTrade;
        feePercent = feePercent == null ? BigDecimal.ZERO : feePercent;
        slippagePercent = slippagePercent == null ? BigDecimal.ZERO : slippagePercent;
        if (feePerTrade.signum() < 0 || feePercent.signum() < 0 || slippagePercent.signum() < 0) {
            throw new IllegalArgumentException("Fees and slippage cannot be negative");
        }
    }
}
