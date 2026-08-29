package com.tradingcockpit.domain.indicator;

import java.math.BigDecimal;
import java.util.List;

/** Bollinger bands, aligned with the input series. */
public record BollingerBands(List<BigDecimal> middle, List<BigDecimal> upper, List<BigDecimal> lower) {
}
