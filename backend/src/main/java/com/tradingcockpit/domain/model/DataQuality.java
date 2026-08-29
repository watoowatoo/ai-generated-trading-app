package com.tradingcockpit.domain.model;

/**
 * Honest labelling of the origin of market data. The UI must always show this value so a
 * beginner can never mistake simulated data for a real-time market feed.
 */
public enum DataQuality {
    /** Deterministically generated demo data. Not a real market. */
    SIMULATED,
    /** Real market data, delayed (typically 15 minutes). */
    DELAYED,
    /** Real market data, streamed in real time. */
    REAL_TIME
}
