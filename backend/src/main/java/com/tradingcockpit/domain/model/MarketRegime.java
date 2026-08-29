package com.tradingcockpit.domain.model;

/** Coarse classification of current market behaviour. */
public enum MarketRegime {
    TRENDING_UP,
    TRENDING_DOWN,
    SIDEWAYS,
    HIGH_VOLATILITY,
    LOW_VOLATILITY,
    UNKNOWN
}
