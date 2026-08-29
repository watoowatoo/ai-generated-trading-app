package com.tradingcockpit.application.service;

import com.tradingcockpit.application.port.InstrumentDescriptor;
import com.tradingcockpit.application.port.MarketDataProvider;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.Quote;
import com.tradingcockpit.domain.model.SessionStatus;
import com.tradingcockpit.domain.model.Timeframe;
import com.tradingcockpit.domain.strategy.MarketContext;
import com.tradingcockpit.infrastructure.persistence.entity.InstrumentEntity;
import com.tradingcockpit.infrastructure.persistence.repository.InstrumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * Access to instruments and price history through the {@link MarketDataProvider} port.
 *
 * <p>Instrument metadata is mirrored into the database so watchlists can reference symbols,
 * but prices are always read from the provider and always carry their data quality label.</p>
 */
@Service
public class MarketDataService {

    private final MarketDataProvider provider;
    private final InstrumentRepository instrumentRepository;
    private final Clock clock;

    public MarketDataService(MarketDataProvider provider, InstrumentRepository instrumentRepository, Clock clock) {
        this.provider = provider;
        this.instrumentRepository = instrumentRepository;
        this.clock = clock;
    }

    /** Mirrors the provider universe into the database; called once at start-up. */
    @Transactional
    public int syncInstruments() {
        int synced = 0;
        for (InstrumentDescriptor descriptor : provider.getInstruments()) {
            InstrumentEntity entity = instrumentRepository.findBySymbolIgnoreCase(descriptor.symbol())
                    .orElseGet(InstrumentEntity::new);
            if (entity.getId() == null) {
                entity.setCreatedAt(clock.instant());
            }
            entity.setSymbol(descriptor.symbol());
            entity.setName(descriptor.name());
            entity.setExchange(descriptor.exchange());
            entity.setCurrency(descriptor.currency());
            entity.setAssetType(descriptor.assetType());
            entity.setTickSize(descriptor.tickSize());
            entity.setIndex("INDEX".equalsIgnoreCase(descriptor.assetType()));
            entity.setProvider(provider.providerId());
            instrumentRepository.save(entity);
            synced++;
        }
        return synced;
    }

    @Transactional(readOnly = true)
    public List<InstrumentEntity> searchInstruments(String query) {
        if (query == null || query.isBlank()) {
            return instrumentRepository.findAllByOrderBySymbolAsc();
        }
        return instrumentRepository
                .findByNameContainingIgnoreCaseOrSymbolContainingIgnoreCaseOrderBySymbolAsc(query.trim(), query.trim());
    }

    @Transactional(readOnly = true)
    public InstrumentEntity requireInstrument(String symbol) {
        return instrumentRepository.findBySymbolIgnoreCase(symbol)
                .orElseThrow(() -> new NotFoundException("Unknown instrument: " + symbol));
    }

    public Quote getQuote(String symbol) {
        requireInstrument(symbol);
        return provider.getLatestQuote(symbol);
    }

    /** Most recent {@code limit} candles of the requested timeframe. */
    public CandleSeries getCandles(String symbol, Timeframe timeframe, int limit) {
        requireInstrument(symbol);
        CandleSeries series = provider.getHistoricalCandles(symbol, timeframe, null, null);
        if (limit <= 0 || series.size() <= limit) {
            return series;
        }
        return new CandleSeries(series.symbol(), timeframe,
                series.candles().subList(series.size() - limit, series.size()));
    }

    public CandleSeries getCandles(String symbol, Timeframe timeframe, Instant from, Instant to) {
        requireInstrument(symbol);
        return provider.getHistoricalCandles(symbol, timeframe, from, to);
    }

    /**
     * Builds the context a strategy is evaluated against. The context is created from closed
     * candles only, so it contains no information from the future.
     */
    public MarketContext getMarketContext(String symbol, Timeframe timeframe, int lookback) {
        CandleSeries series = getCandles(symbol, timeframe, lookback);
        if (series.isEmpty()) {
            throw new BusinessRuleException("No market data available for " + symbol);
        }
        return MarketContext.of(series, provider.sessionZone(), provider.dataQuality());
    }

    public SessionStatus sessionStatus() {
        return provider.sessionStatus(clock.instant());
    }

    public boolean sessionOpen() {
        return sessionStatus() == SessionStatus.OPEN;
    }

    public ZoneId sessionZone() {
        return provider.sessionZone();
    }

    public MarketDataProvider provider() {
        return provider;
    }
}
