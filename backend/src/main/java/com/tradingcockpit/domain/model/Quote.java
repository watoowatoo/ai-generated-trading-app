package com.tradingcockpit.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Latest known price for an instrument. {@link DataQuality} makes the origin of the price
 * explicit so simulated prices are never presented as real-time market data.
 */
public record Quote(
        String symbol,
        Instant timestamp,
        BigDecimal bid,
        BigDecimal ask,
        BigDecimal last,
        BigDecimal dayVolume,
        BigDecimal previousClose,
        DataQuality quality
) {
    public BigDecimal spread() {
        return ask.subtract(bid);
    }

    public BigDecimal changePercent() {
        return Prices.percentChange(previousClose, last);
    }
}
