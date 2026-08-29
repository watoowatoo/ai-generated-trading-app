package com.tradingcockpit.application.port;

import java.math.BigDecimal;

/** Instrument metadata as returned by a market data provider. */
public record InstrumentDescriptor(
        String symbol,
        String name,
        String exchange,
        String currency,
        String assetType,
        BigDecimal tickSize
) {
}
