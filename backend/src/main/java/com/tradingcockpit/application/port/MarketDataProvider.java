package com.tradingcockpit.application.port;

import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.DataQuality;
import com.tradingcockpit.domain.model.Quote;
import com.tradingcockpit.domain.model.SessionStatus;
import com.tradingcockpit.domain.model.Timeframe;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * Port to any source of market data. The application only ever talks to this interface, so a
 * broker or vendor feed can be added later without touching the strategy, risk or backtesting
 * code.
 *
 * <p>{@link #dataQuality()} is part of the contract on purpose: every price that reaches the
 * UI is labelled as simulated, delayed or real time, and simulated prices are never presented
 * as a live market feed.</p>
 */
public interface MarketDataProvider {

    String providerId();

    DataQuality dataQuality();

    ZoneId sessionZone();

    SessionStatus sessionStatus(Instant at);

    List<InstrumentDescriptor> getInstruments();

    CandleSeries getHistoricalCandles(String symbol, Timeframe timeframe, Instant from, Instant to);

    Quote getLatestQuote(String symbol);

    MarketSubscription subscribeToQuotes(Collection<String> symbols, Consumer<Quote> listener);

    MarketSubscription subscribeToCandles(String symbol, Timeframe timeframe, Consumer<Candle> listener);
}
