package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.Side;

import java.util.List;
import java.util.Optional;

/**
 * Result of evaluating a strategy against a {@link MarketContext}: which side (if any) the
 * strategy is currently interested in, and the conditions that support or contradict it.
 *
 * <p>Contradicting conditions are always reported, also when a setup is found. Hiding them
 * would give a beginner a one sided view of the trade.</p>
 */
public record StrategyEvaluation(
        Side candidateSide,
        List<String> supportingConditions,
        List<String> contradictingConditions,
        int baseStrength
) {

    public StrategyEvaluation {
        supportingConditions = List.copyOf(supportingConditions);
        contradictingConditions = List.copyOf(contradictingConditions);
        baseStrength = Math.max(0, Math.min(100, baseStrength));
    }

    public static StrategyEvaluation noSetup(List<String> contradictingConditions) {
        return new StrategyEvaluation(null, List.of(), contradictingConditions, 0);
    }

    public Optional<Side> side() {
        return Optional.ofNullable(candidateSide);
    }

    public boolean hasSetup() {
        return candidateSide != null;
    }
}
