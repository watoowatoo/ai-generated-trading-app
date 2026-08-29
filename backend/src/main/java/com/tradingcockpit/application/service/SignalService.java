package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.model.Timeframe;
import com.tradingcockpit.domain.strategy.MarketContext;
import com.tradingcockpit.domain.strategy.TradingSignal;
import com.tradingcockpit.domain.strategy.TradingStrategy;
import com.tradingcockpit.infrastructure.persistence.entity.InstrumentEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Scans instruments for potential setups.
 *
 * <p>A signal describes a <em>possible</em> setup with its supporting and contradicting
 * conditions. It is never a prediction, and the strength score is a rule based score, not a
 * calibrated probability of profit.</p>
 */
@Service
public class SignalService {

    private static final Logger log = LoggerFactory.getLogger(SignalService.class);
    private static final int LOOKBACK_CANDLES = 300;

    private final MarketDataService marketDataService;
    private final StrategyCatalogService strategyCatalog;

    public SignalService(MarketDataService marketDataService, StrategyCatalogService strategyCatalog) {
        this.marketDataService = marketDataService;
        this.strategyCatalog = strategyCatalog;
    }

    /** Signals for the given symbols, strongest first. */
    public List<TradingSignal> scan(List<String> symbols, Timeframe timeframe, String strategyId) {
        List<TradingStrategy> strategies = strategyId == null
                ? strategyCatalog.findAll()
                : List.of(strategyCatalog.require(strategyId));

        List<TradingSignal> signals = new ArrayList<>();
        for (String symbol : symbols) {
            MarketContext context;
            try {
                context = marketDataService.getMarketContext(symbol, timeframe, LOOKBACK_CANDLES);
            } catch (RuntimeException e) {
                log.warn("Skipping signal scan for {}: {}", symbol, e.getMessage());
                continue;
            }
            for (TradingStrategy strategy : strategies) {
                Optional<TradingSignal> signal = strategy.generateSignal(context);
                signal.ifPresent(signals::add);
            }
        }
        signals.sort(Comparator.comparingInt(TradingSignal::strength).reversed());
        return signals;
    }

    public List<TradingSignal> scanAll(List<InstrumentEntity> instruments, Timeframe timeframe, String strategyId) {
        return scan(instruments.stream().map(InstrumentEntity::getSymbol).toList(), timeframe, strategyId);
    }
}
