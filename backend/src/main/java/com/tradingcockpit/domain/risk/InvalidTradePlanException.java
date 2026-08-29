package com.tradingcockpit.domain.risk;

import java.util.List;

/**
 * Thrown when a trade plan is mathematically impossible (for example a stop on the wrong side
 * of the entry). Such a plan is never silently corrected: the user must fix it.
 */
public class InvalidTradePlanException extends RuntimeException {

    private final List<String> reasons;

    public InvalidTradePlanException(List<String> reasons) {
        super("Invalid trade plan: " + String.join("; ", reasons));
        this.reasons = List.copyOf(reasons);
    }

    public List<String> getReasons() {
        return reasons;
    }
}
