package com.tradingcockpit.infrastructure.marketdata;

import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Timeframe;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic generator of demo one-minute candles.
 *
 * <p>The generator is seeded from the symbol and the session date, so the same symbol and day
 * always produce exactly the same candles. That makes demo mode reproducible: a backtest run
 * twice gives identical numbers, and screenshots in the documentation stay valid.</p>
 *
 * <p>The price path is a simple random walk with a small session drift plus an intraday
 * volume profile (high at the open and the close, quiet around midday). It looks like a market
 * but it <em>is not</em> a market: everything produced here is labelled
 * {@link com.tradingcockpit.domain.model.DataQuality#SIMULATED}.</p>
 */
public class DemoCandleGenerator {

    private static final LocalTime SESSION_OPEN = LocalTime.of(9, 30);
    private static final LocalTime SESSION_CLOSE = LocalTime.of(16, 0);
    private static final int MINUTES_PER_SESSION = 390;

    private final ZoneId sessionZone;

    public DemoCandleGenerator(ZoneId sessionZone) {
        this.sessionZone = sessionZone;
    }

    /** One-minute candles for a single regular trading session. */
    public List<Candle> generateSession(String symbol, LocalDate session, BigDecimal previousClose) {
        long seed = ((long) symbol.hashCode() << 20) ^ session.toEpochDay();
        Random random = new Random(seed);

        // Base volatility is derived from the symbol so different instruments behave
        // differently but always in a reproducible way.
        double dailyVolatility = 0.008 + (Math.abs(symbol.hashCode() % 7)) * 0.002;
        double perMinuteVolatility = dailyVolatility / Math.sqrt(MINUTES_PER_SESSION);
        double drift = (random.nextDouble() - 0.5) * dailyVolatility;
        double baseVolume = 4000 + Math.abs(symbol.hashCode() % 5) * 1500;

        List<Candle> candles = new ArrayList<>(MINUTES_PER_SESSION);
        double price = previousClose.doubleValue();
        // A small overnight gap makes previous-day levels meaningful.
        price = price * (1 + (random.nextDouble() - 0.5) * dailyVolatility * 0.6);

        ZonedDateTime cursor = ZonedDateTime.of(session, SESSION_OPEN, sessionZone);
        for (int minute = 0; minute < MINUTES_PER_SESSION; minute++) {
            double shape = intradayShape(minute);
            double step = (random.nextGaussian() * perMinuteVolatility + drift / MINUTES_PER_SESSION) * shape;
            double open = price;
            double close = open * (1 + step);
            double wick = Math.abs(random.nextGaussian()) * perMinuteVolatility * open * 0.6;
            double high = Math.max(open, close) + wick;
            double low = Math.min(open, close) - wick;
            if (low <= 0) {
                low = Math.min(open, close) * 0.99;
            }
            long volume = Math.round(baseVolume * shape * (0.6 + random.nextDouble() * 0.8));

            candles.add(new Candle(
                    cursor.toInstant(),
                    round(open),
                    round(high),
                    round(low),
                    round(close),
                    BigDecimal.valueOf(volume)));
            price = close;
            cursor = cursor.plusMinutes(1);
        }
        return candles;
    }

    /** U-shaped intraday activity profile: busy open, quiet midday, busy close. */
    private double intradayShape(int minute) {
        double x = (double) minute / MINUTES_PER_SESSION;
        return 0.6 + 1.4 * (Math.pow(2 * x - 1, 2));
    }

    /** Aggregates one-minute candles into the requested timeframe. */
    public List<Candle> aggregate(List<Candle> oneMinuteCandles, Timeframe timeframe) {
        if (timeframe == Timeframe.M1) {
            return List.copyOf(oneMinuteCandles);
        }
        Duration bucket = timeframe.duration();
        List<Candle> result = new ArrayList<>();
        Instant bucketStart = null;
        BigDecimal open = null;
        BigDecimal high = null;
        BigDecimal low = null;
        BigDecimal close = null;
        BigDecimal volume = BigDecimal.ZERO;

        for (Candle candle : oneMinuteCandles) {
            Instant start = bucketStartFor(candle.openTime(), timeframe, bucket);
            if (bucketStart == null) {
                bucketStart = start;
            } else if (!start.equals(bucketStart)) {
                result.add(new Candle(bucketStart, open, high, low, close, volume));
                bucketStart = start;
                open = null;
                volume = BigDecimal.ZERO;
            }
            if (open == null) {
                open = candle.open();
                high = candle.high();
                low = candle.low();
            }
            high = high.max(candle.high());
            low = low.min(candle.low());
            close = candle.close();
            volume = volume.add(candle.volume());
        }
        if (bucketStart != null && open != null) {
            result.add(new Candle(bucketStart, open, high, low, close, volume));
        }
        return result;
    }

    private Instant bucketStartFor(Instant time, Timeframe timeframe, Duration bucket) {
        if (timeframe == Timeframe.D1) {
            LocalDate date = time.atZone(sessionZone).toLocalDate();
            return ZonedDateTime.of(date, SESSION_OPEN, sessionZone).toInstant();
        }
        // Intraday buckets are anchored to the session open so a 5 minute bar always starts at
        // 09:30, 09:35, ... instead of at an arbitrary wall clock offset.
        ZonedDateTime zoned = time.atZone(sessionZone);
        ZonedDateTime sessionOpen = ZonedDateTime.of(zoned.toLocalDate(), SESSION_OPEN, sessionZone);
        long minutesFromOpen = Duration.between(sessionOpen, zoned).toMinutes();
        long bucketMinutes = bucket.toMinutes();
        long bucketIndex = Math.floorDiv(minutesFromOpen, bucketMinutes);
        return sessionOpen.plusMinutes(bucketIndex * bucketMinutes).toInstant();
    }

    /** Regular trading sessions (Monday to Friday) in the given range, most recent last. */
    public List<LocalDate> sessionDates(LocalDate from, LocalDate to) {
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            switch (date.getDayOfWeek()) {
                case SATURDAY, SUNDAY -> {
                }
                default -> dates.add(date);
            }
        }
        return dates;
    }

    public LocalTime sessionOpen() {
        return SESSION_OPEN;
    }

    public LocalTime sessionClose() {
        return SESSION_CLOSE;
    }

    private BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(Prices.MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
