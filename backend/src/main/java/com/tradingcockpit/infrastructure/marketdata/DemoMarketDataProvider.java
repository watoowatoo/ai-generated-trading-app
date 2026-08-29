package com.tradingcockpit.infrastructure.marketdata;

import com.tradingcockpit.application.port.InstrumentDescriptor;
import com.tradingcockpit.application.port.MarketDataProvider;
import com.tradingcockpit.application.port.MarketSubscription;
import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.DataQuality;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Quote;
import com.tradingcockpit.domain.model.SessionStatus;
import com.tradingcockpit.domain.model.Timeframe;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Market data provider that generates deterministic demo data, so the whole application runs
 * locally without any vendor account or API key.
 *
 * <p>Everything returned by this provider is labelled {@link DataQuality#SIMULATED}. It is not
 * a market feed, it is not delayed real data, and it must never be presented as either.</p>
 */
public class DemoMarketDataProvider implements MarketDataProvider {

    private static final int HISTORY_DAYS = 120;

    private final ZoneId sessionZone;
    private final Clock clock;
    private final DemoCandleGenerator generator;
    private final List<DemoInstrument> universe;
    private final Map<String, List<Candle>> minuteCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "demo-market-data");
                thread.setDaemon(true);
                return thread;
            });

    public DemoMarketDataProvider(ZoneId sessionZone, Clock clock) {
        this.sessionZone = sessionZone;
        this.clock = clock;
        this.generator = new DemoCandleGenerator(sessionZone);
        this.universe = DemoInstrument.defaultUniverse();
    }

    @Override
    public String providerId() {
        return "demo";
    }

    @Override
    public DataQuality dataQuality() {
        return DataQuality.SIMULATED;
    }

    @Override
    public ZoneId sessionZone() {
        return sessionZone;
    }

    @Override
    public SessionStatus sessionStatus(Instant at) {
        ZonedDateTime zoned = at.atZone(sessionZone);
        if (zoned.getDayOfWeek() == DayOfWeek.SATURDAY || zoned.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return SessionStatus.CLOSED;
        }
        LocalTime time = zoned.toLocalTime();
        if (time.isBefore(LocalTime.of(4, 0))) {
            return SessionStatus.CLOSED;
        }
        if (time.isBefore(generator.sessionOpen())) {
            return SessionStatus.PRE_MARKET;
        }
        if (time.isBefore(generator.sessionClose())) {
            return SessionStatus.OPEN;
        }
        if (time.isBefore(LocalTime.of(20, 0))) {
            return SessionStatus.AFTER_HOURS;
        }
        return SessionStatus.CLOSED;
    }

    @Override
    public List<InstrumentDescriptor> getInstruments() {
        return universe.stream().map(DemoInstrument::toDescriptor).toList();
    }

    @Override
    public CandleSeries getHistoricalCandles(String symbol, Timeframe timeframe, Instant from, Instant to) {
        List<Candle> minutes = minuteCandles(symbol);
        List<Candle> aggregated = generator.aggregate(minutes, timeframe);
        List<Candle> filtered = aggregated.stream()
                .filter(c -> (from == null || !c.openTime().isBefore(from))
                        && (to == null || c.openTime().isBefore(to)))
                .toList();
        return new CandleSeries(symbol, timeframe, filtered);
    }

    @Override
    public Quote getLatestQuote(String symbol) {
        List<Candle> minutes = minuteCandles(symbol);
        if (minutes.isEmpty()) {
            throw new IllegalStateException("No demo data for symbol " + symbol);
        }
        Candle last = minutes.get(minutes.size() - 1);
        LocalDate lastSession = last.openTime().atZone(sessionZone).toLocalDate();

        BigDecimal dayVolume = BigDecimal.ZERO;
        BigDecimal previousClose = null;
        for (Candle candle : minutes) {
            LocalDate session = candle.openTime().atZone(sessionZone).toLocalDate();
            if (session.equals(lastSession)) {
                dayVolume = dayVolume.add(candle.volume());
            } else if (session.isBefore(lastSession)) {
                previousClose = candle.close();
            }
        }
        if (previousClose == null) {
            previousClose = minutes.get(0).open();
        }
        // A symmetric spread of a few basis points keeps bid/ask realistic without pretending
        // to model a real order book.
        BigDecimal halfSpread = last.close().multiply(BigDecimal.valueOf(0.0002));
        return new Quote(
                symbol,
                last.openTime().plus(Duration.ofMinutes(1)),
                Prices.money(last.close().subtract(halfSpread)),
                Prices.money(last.close().add(halfSpread)),
                Prices.money(last.close()),
                dayVolume,
                Prices.money(previousClose),
                DataQuality.SIMULATED);
    }

    @Override
    public MarketSubscription subscribeToQuotes(Collection<String> symbols, Consumer<Quote> listener) {
        List<String> requested = List.copyOf(symbols);
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            for (String symbol : requested) {
                try {
                    listener.accept(getLatestQuote(symbol));
                } catch (RuntimeException ignored) {
                    // A failing listener must never kill the scheduler thread.
                }
            }
        }, 0, 2, TimeUnit.SECONDS);
        return () -> future.cancel(true);
    }

    @Override
    public MarketSubscription subscribeToCandles(String symbol, Timeframe timeframe, Consumer<Candle> listener) {
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            try {
                CandleSeries series = getHistoricalCandles(symbol, timeframe, null, null);
                if (!series.isEmpty()) {
                    listener.accept(series.last());
                }
            } catch (RuntimeException ignored) {
                // see above
            }
        }, 0, Math.max(5, timeframe.duration().toSeconds() / 6), TimeUnit.SECONDS);
        return () -> future.cancel(true);
    }

    /**
     * Generates (and caches) the one-minute history of a symbol. Only bars whose close time is
     * in the past are returned: a demo feed must not hand out candles from the future.
     */
    private List<Candle> minuteCandles(String symbol) {
        return minuteCache.computeIfAbsent(symbol.toUpperCase(), key -> {
            DemoInstrument instrument = universe.stream()
                    .filter(i -> i.symbol().equalsIgnoreCase(key))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown demo symbol: " + key));

            Instant now = clock.instant();
            LocalDate today = now.atZone(sessionZone).toLocalDate();
            List<LocalDate> sessions = generator.sessionDates(today.minusDays(HISTORY_DAYS), today);
            List<Candle> all = new ArrayList<>();
            BigDecimal previousClose = instrument.basePrice();
            for (LocalDate session : sessions) {
                List<Candle> sessionCandles = generator.generateSession(key, session, previousClose);
                for (Candle candle : sessionCandles) {
                    if (candle.openTime().plus(Duration.ofMinutes(1)).isAfter(now)) {
                        break;
                    }
                    all.add(candle);
                }
                if (!sessionCandles.isEmpty()) {
                    previousClose = sessionCandles.get(sessionCandles.size() - 1).close();
                }
            }
            return List.copyOf(all);
        });
    }

    /** Clears the generated history; used when demo data must be regenerated. */
    public void clearCache() {
        minuteCache.clear();
    }
}
