package com.tradingcockpit.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable, chronologically ordered series of candles for one symbol and one timeframe.
 *
 * <p>Backtests and the signal engine only ever receive a series truncated at the bar being
 * evaluated ({@link #upTo(int)}), which structurally prevents look-ahead bias.</p>
 */
public final class CandleSeries {

    private final String symbol;
    private final Timeframe timeframe;
    private final List<Candle> candles;

    public CandleSeries(String symbol, Timeframe timeframe, List<Candle> candles) {
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.timeframe = Objects.requireNonNull(timeframe, "timeframe");
        List<Candle> copy = new ArrayList<>(Objects.requireNonNull(candles, "candles"));
        copy.sort((a, b) -> a.openTime().compareTo(b.openTime()));
        for (int i = 1; i < copy.size(); i++) {
            if (copy.get(i).openTime().equals(copy.get(i - 1).openTime())) {
                throw new IllegalArgumentException("Duplicate candle timestamp: " + copy.get(i).openTime());
            }
        }
        this.candles = Collections.unmodifiableList(copy);
    }

    public static CandleSeries empty(String symbol, Timeframe timeframe) {
        return new CandleSeries(symbol, timeframe, List.of());
    }

    public String symbol() {
        return symbol;
    }

    public Timeframe timeframe() {
        return timeframe;
    }

    public List<Candle> candles() {
        return candles;
    }

    public int size() {
        return candles.size();
    }

    public boolean isEmpty() {
        return candles.isEmpty();
    }

    public Candle get(int index) {
        return candles.get(index);
    }

    public Candle last() {
        if (candles.isEmpty()) {
            throw new IllegalStateException("Candle series is empty");
        }
        return candles.get(candles.size() - 1);
    }

    /** Series containing candles 0..index (inclusive). Used to avoid look-ahead bias. */
    public CandleSeries upTo(int index) {
        if (index < 0 || index >= candles.size()) {
            throw new IndexOutOfBoundsException("index " + index + " for size " + candles.size());
        }
        return new CandleSeries(symbol, timeframe, candles.subList(0, index + 1));
    }

    public CandleSeries between(Instant fromInclusive, Instant toExclusive) {
        List<Candle> filtered = candles.stream()
                .filter(c -> !c.openTime().isBefore(fromInclusive) && c.openTime().isBefore(toExclusive))
                .toList();
        return new CandleSeries(symbol, timeframe, filtered);
    }

    public List<BigDecimal> closes() {
        return candles.stream().map(Candle::close).toList();
    }

    public List<BigDecimal> highs() {
        return candles.stream().map(Candle::high).toList();
    }

    public List<BigDecimal> lows() {
        return candles.stream().map(Candle::low).toList();
    }

    public List<BigDecimal> volumes() {
        return candles.stream().map(Candle::volume).toList();
    }
}
