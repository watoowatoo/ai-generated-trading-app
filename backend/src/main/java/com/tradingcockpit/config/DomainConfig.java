package com.tradingcockpit.config;

import com.tradingcockpit.application.port.MarketDataProvider;
import com.tradingcockpit.domain.backtest.BacktestEngine;
import com.tradingcockpit.domain.risk.RiskEngine;
import com.tradingcockpit.domain.risk.TradePlanCalculator;
import com.tradingcockpit.domain.strategy.TradingStrategy;
import com.tradingcockpit.domain.strategy.impl.BreakoutStrategy;
import com.tradingcockpit.domain.strategy.impl.MeanReversionStrategy;
import com.tradingcockpit.domain.strategy.impl.MomentumStrategy;
import com.tradingcockpit.domain.strategy.impl.MovingAverageCrossoverStrategy;
import com.tradingcockpit.domain.strategy.impl.PullbackStrategy;
import com.tradingcockpit.domain.strategy.impl.TrendFollowingStrategy;
import com.tradingcockpit.domain.strategy.impl.VwapPullbackStrategy;
import com.tradingcockpit.infrastructure.marketdata.DemoMarketDataProvider;
import com.tradingcockpit.domain.broker.ExecutionSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

/**
 * Wires the pure domain classes into the Spring context. The domain itself has no Spring
 * dependency, which keeps the financial logic testable without a container.
 */
@Configuration
public class DomainConfig {

    @Bean
    public TradePlanCalculator tradePlanCalculator() {
        return new TradePlanCalculator();
    }

    /** Fees and slippage used by the paper broker; kept in one place so the simulation is consistent. */
    @Bean
    public ExecutionSettings executionSettings() {
        return ExecutionSettings.defaults();
    }

    @Bean
    public RiskEngine riskEngine() {
        return new RiskEngine();
    }

    @Bean
    public BacktestEngine backtestEngine(TradePlanCalculator tradePlanCalculator) {
        return new BacktestEngine(tradePlanCalculator);
    }

    /** The bundled educational example strategies. */
    @Bean
    public List<TradingStrategy> tradingStrategies() {
        return List.of(
                new TrendFollowingStrategy(),
                new MovingAverageCrossoverStrategy(),
                new VwapPullbackStrategy(),
                new BreakoutStrategy(),
                new PullbackStrategy(),
                new MomentumStrategy(),
                new MeanReversionStrategy());
    }

    /**
     * Market data provider. Only the demo provider ships with the application; a vendor or
     * broker feed can be added by implementing {@link MarketDataProvider} and selecting it
     * with {@code app.market-data-provider}.
     */
    @Bean
    public MarketDataProvider marketDataProvider(AppProperties properties, Clock clock) {
        String provider = properties.marketDataProvider();
        if (!"demo".equalsIgnoreCase(provider)) {
            throw new IllegalStateException("Unknown market data provider '" + provider
                    + "'. Only 'demo' is bundled with this application.");
        }
        return new DemoMarketDataProvider(ZoneId.of(properties.sessionZone()), clock);
    }
}
