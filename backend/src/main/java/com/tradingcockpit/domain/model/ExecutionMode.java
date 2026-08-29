package com.tradingcockpit.domain.model;

/**
 * Execution mode of the application. PAPER is the default and the only mode implemented;
 * LIVE exists so a real broker adapter can be plugged in later without touching the
 * strategy or risk domain.
 */
public enum ExecutionMode {
    PAPER,
    LIVE
}
