package com.tradingcockpit.domain.indicator;

import java.math.BigDecimal;
import java.time.LocalDate;

/** High, low and close of the previous trading session. */
public record PreviousSessionLevels(LocalDate session, BigDecimal high, BigDecimal low, BigDecimal close) {
}
