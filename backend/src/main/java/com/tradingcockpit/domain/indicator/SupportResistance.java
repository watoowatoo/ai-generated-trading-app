package com.tradingcockpit.domain.indicator;

import java.math.BigDecimal;
import java.util.List;

/** Recent swing based support and resistance levels. */
public record SupportResistance(List<BigDecimal> support, List<BigDecimal> resistance) {
}
