package com.tradingcockpit.domain.indicator;

import java.math.BigDecimal;
import java.util.List;

/** MACD line, signal line and histogram, aligned with the input series. */
public record MacdResult(List<BigDecimal> macdLine, List<BigDecimal> signalLine, List<BigDecimal> histogram) {
}
