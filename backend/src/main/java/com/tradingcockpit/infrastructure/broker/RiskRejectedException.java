package com.tradingcockpit.infrastructure.broker;

import com.tradingcockpit.domain.risk.RiskDecision;
import com.tradingcockpit.domain.risk.TradePlan;

/**
 * Raised when the risk engine refuses an order. The decision and the plan are carried so the
 * API can explain to the user exactly which of their own rules the trade would have broken.
 */
public class RiskRejectedException extends RuntimeException {

    private final transient RiskDecision decision;
    private final transient TradePlan plan;

    public RiskRejectedException(RiskDecision decision, TradePlan plan) {
        super("The trade was rejected by your risk rules.");
        this.decision = decision;
        this.plan = plan;
    }

    public RiskDecision getDecision() {
        return decision;
    }

    public TradePlan getPlan() {
        return plan;
    }
}
