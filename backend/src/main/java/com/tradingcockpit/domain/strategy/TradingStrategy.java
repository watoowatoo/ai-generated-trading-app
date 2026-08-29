package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.MarketRegime;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Extension point for day-trading strategies.
 *
 * <p>Every strategy is an <em>educational example</em>. Implementations must describe the
 * situations in which they should not be used, so a beginner learns that a strategy is a set
 * of conditions and not a money machine.</p>
 */
public interface TradingStrategy {

    String getId();

    String getName();

    String getDescription();

    List<String> getRequiredIndicators();

    /** Regimes the strategy is designed for. Signals outside these regimes are penalised. */
    Set<MarketRegime> getSuitableRegimes();

    List<String> getEntryConditions();

    List<String> getExitConditions();

    String getStopLossMethodology();

    String getTakeProfitMethodology();

    List<String> getPreferredMarketConditions();

    /** Conditions under which the strategy should explicitly NOT be used. */
    List<String> getAvoidWhen();

    List<String> getRiskConsiderations();

    /** "Learn before using" checklist shown before the strategy can be selected. */
    List<String> getLearnBeforeUsing();

    List<ExampleTrade> getExampleTrades();

    StrategyEvaluation evaluate(MarketContext context);

    Optional<TradingSignal> generateSignal(MarketContext context);

    String explainSignal(MarketContext context);

    /** Every strategy in this application is educational; no strategy is guaranteed profitable. */
    default boolean isEducationalExample() {
        return true;
    }
}
