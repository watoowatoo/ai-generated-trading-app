package com.tradingcockpit.domain.risk;

import java.util.List;

/** Result of {@code RiskEngine.validateTrade}. */
public record RiskDecision(RiskDecisionStatus status, List<RiskFinding> findings) {

    public RiskDecision {
        findings = List.copyOf(findings);
    }

    public boolean approved() {
        return status != RiskDecisionStatus.REJECTED;
    }

    public List<RiskFinding> rejections() {
        return findings.stream().filter(f -> f.severity() == RiskDecisionStatus.REJECTED).toList();
    }

    public List<RiskFinding> warnings() {
        return findings.stream().filter(f -> f.severity() == RiskDecisionStatus.WARNING).toList();
    }
}
