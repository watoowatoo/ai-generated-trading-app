package com.tradingcockpit.domain.model;

/** Lifecycle of a (simulated) order. */
public enum OrderStatus {
    NEW,
    PARTIALLY_FILLED,
    FILLED,
    CANCELLED,
    REJECTED
}
