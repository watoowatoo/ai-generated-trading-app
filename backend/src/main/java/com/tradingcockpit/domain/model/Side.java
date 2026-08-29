package com.tradingcockpit.domain.model;

/**
 * Direction of a trade or signal. Day trading supports both long and short setups.
 */
public enum Side {
    LONG,
    SHORT;

    public Side opposite() {
        return this == LONG ? SHORT : LONG;
    }
}
