package com.tradingcockpit.domain.risk;

/**
 * One reason why a trade was rejected or flagged.
 *
 * @param code       stable machine readable identifier
 * @param severity   REJECTED for blocking rules, WARNING for advisory rules
 * @param message    what happened, in plain language
 * @param suggestion what the user can do about it
 */
public record RiskFinding(String code, RiskDecisionStatus severity, String message, String suggestion) {

    public static RiskFinding rejection(String code, String message, String suggestion) {
        return new RiskFinding(code, RiskDecisionStatus.REJECTED, message, suggestion);
    }

    public static RiskFinding warning(String code, String message, String suggestion) {
        return new RiskFinding(code, RiskDecisionStatus.WARNING, message, suggestion);
    }
}
