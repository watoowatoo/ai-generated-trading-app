package com.tradingcockpit.domain.backtest;

import java.math.BigDecimal;
import java.time.Instant;

/** One point of the equity curve. */
public record EquityPoint(Instant timestamp, BigDecimal equity) {
}
