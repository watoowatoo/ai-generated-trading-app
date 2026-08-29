package com.tradingcockpit.domain.model;

import java.time.Duration;

/**
 * Explicit timeframe handling: every candle series is tied to exactly one timeframe so
 * indicator values can never be mixed across resolutions by accident.
 */
public enum Timeframe {
    M1(Duration.ofMinutes(1)),
    M5(Duration.ofMinutes(5)),
    M15(Duration.ofMinutes(15)),
    M30(Duration.ofMinutes(30)),
    H1(Duration.ofHours(1)),
    D1(Duration.ofDays(1));

    private final Duration duration;

    Timeframe(Duration duration) {
        this.duration = duration;
    }

    public Duration duration() {
        return duration;
    }

    public boolean isIntraday() {
        return this != D1;
    }
}
