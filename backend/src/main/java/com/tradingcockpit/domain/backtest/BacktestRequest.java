package com.tradingcockpit.domain.backtest;

import com.tradingcockpit.domain.broker.ExecutionSettings;
import com.tradingcockpit.domain.model.CandleSeries;

import java.math.BigDecimal;
import java.time.ZoneId;

/**
 * Input of a backtest run.
 *
 * @param series               full candle series; the engine only ever exposes past bars to the strategy
 * @param startingCapital      initial account equity
 * @param riskPerTradePercent  percentage of equity risked per trade
 * @param executionSettings    fee and slippage model
 * @param sessionZone          exchange time zone, used for session boundaries and VWAP
 * @param warmupBars           bars reserved for indicator warm up before the first signal
 * @param allowFractional      whether fractional units may be traded
 * @param closeAtSessionEnd    day-trading rule: open positions are closed at the end of the session
 */
public record BacktestRequest(
        CandleSeries series,
        BigDecimal startingCapital,
        BigDecimal riskPerTradePercent,
        ExecutionSettings executionSettings,
        ZoneId sessionZone,
        int warmupBars,
        boolean allowFractional,
        boolean closeAtSessionEnd
) {
}
