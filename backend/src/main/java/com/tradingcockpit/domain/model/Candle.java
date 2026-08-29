package com.tradingcockpit.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * An OHLCV bar. {@code openTime} is the UTC instant at which the bar opened; the bar covers
 * {@code [openTime, openTime + timeframe)}. Prices use {@link BigDecimal} because financial
 * values must never be represented with binary floating point.
 */
public record Candle(
        Instant openTime,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        BigDecimal volume
) {
    public Candle {
        Objects.requireNonNull(openTime, "openTime");
        Objects.requireNonNull(open, "open");
        Objects.requireNonNull(high, "high");
        Objects.requireNonNull(low, "low");
        Objects.requireNonNull(close, "close");
        Objects.requireNonNull(volume, "volume");
        if (high.compareTo(low) < 0) {
            throw new IllegalArgumentException("Candle high must be >= low");
        }
        if (volume.signum() < 0) {
            throw new IllegalArgumentException("Candle volume must be >= 0");
        }
    }

    /** Typical price (HLC/3) used by VWAP and several volatility calculations. */
    public BigDecimal typicalPrice() {
        return high.add(low).add(close)
                .divide(BigDecimal.valueOf(3), Prices.SCALE, Prices.ROUNDING);
    }

    public BigDecimal range() {
        return high.subtract(low);
    }

    public boolean bullish() {
        return close.compareTo(open) > 0;
    }
}
