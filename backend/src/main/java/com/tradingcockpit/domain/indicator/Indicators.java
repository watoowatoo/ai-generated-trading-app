package com.tradingcockpit.domain.indicator;

import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.Prices;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure, dependency-free technical indicator calculations.
 *
 * <p>Every method returns a list with exactly the same length as the input series. Positions
 * where the indicator is not yet defined contain {@code null} instead of a made-up value.
 * This alignment is what makes look-ahead bias impossible: the value at index {@code i} is
 * always computed from candles {@code 0..i} only.</p>
 */
public final class Indicators {

    private Indicators() {
    }

    /** Simple moving average of the given values. */
    public static List<BigDecimal> sma(List<BigDecimal> values, int period) {
        requirePeriod(period);
        List<BigDecimal> out = nullList(values.size());
        BigDecimal window = BigDecimal.ZERO;
        for (int i = 0; i < values.size(); i++) {
            window = window.add(values.get(i));
            if (i >= period) {
                window = window.subtract(values.get(i - period));
            }
            if (i >= period - 1) {
                out.set(i, Prices.divide(window, BigDecimal.valueOf(period)));
            }
        }
        return out;
    }

    /**
     * Exponential moving average seeded with the SMA of the first {@code period} values,
     * which is the convention used by most charting platforms.
     */
    public static List<BigDecimal> ema(List<BigDecimal> values, int period) {
        requirePeriod(period);
        List<BigDecimal> out = nullList(values.size());
        if (values.size() < period) {
            return out;
        }
        BigDecimal multiplier = Prices.divide(BigDecimal.valueOf(2), BigDecimal.valueOf(period + 1L));
        BigDecimal seed = BigDecimal.ZERO;
        for (int i = 0; i < period; i++) {
            seed = seed.add(values.get(i));
        }
        BigDecimal previous = Prices.divide(seed, BigDecimal.valueOf(period));
        out.set(period - 1, previous);
        for (int i = period; i < values.size(); i++) {
            previous = values.get(i).subtract(previous).multiply(multiplier).add(previous)
                    .setScale(Prices.SCALE, Prices.ROUNDING);
            out.set(i, previous);
        }
        return out;
    }

    /**
     * Wilder's RSI. Values range from 0 to 100; the first defined value is at index
     * {@code period}.
     */
    public static List<BigDecimal> rsi(List<BigDecimal> closes, int period) {
        requirePeriod(period);
        List<BigDecimal> out = nullList(closes.size());
        if (closes.size() <= period) {
            return out;
        }
        BigDecimal gainSum = BigDecimal.ZERO;
        BigDecimal lossSum = BigDecimal.ZERO;
        for (int i = 1; i <= period; i++) {
            BigDecimal change = closes.get(i).subtract(closes.get(i - 1));
            if (change.signum() > 0) {
                gainSum = gainSum.add(change);
            } else {
                lossSum = lossSum.add(change.abs());
            }
        }
        BigDecimal avgGain = Prices.divide(gainSum, BigDecimal.valueOf(period));
        BigDecimal avgLoss = Prices.divide(lossSum, BigDecimal.valueOf(period));
        out.set(period, rsiFrom(avgGain, avgLoss));
        BigDecimal p = BigDecimal.valueOf(period);
        for (int i = period + 1; i < closes.size(); i++) {
            BigDecimal change = closes.get(i).subtract(closes.get(i - 1));
            BigDecimal gain = change.signum() > 0 ? change : BigDecimal.ZERO;
            BigDecimal loss = change.signum() < 0 ? change.abs() : BigDecimal.ZERO;
            avgGain = Prices.divide(avgGain.multiply(p.subtract(BigDecimal.ONE)).add(gain), p);
            avgLoss = Prices.divide(avgLoss.multiply(p.subtract(BigDecimal.ONE)).add(loss), p);
            out.set(i, rsiFrom(avgGain, avgLoss));
        }
        return out;
    }

    private static BigDecimal rsiFrom(BigDecimal avgGain, BigDecimal avgLoss) {
        if (avgLoss.signum() == 0) {
            return BigDecimal.valueOf(100).setScale(4, Prices.ROUNDING);
        }
        BigDecimal rs = Prices.divide(avgGain, avgLoss);
        return BigDecimal.valueOf(100)
                .subtract(Prices.divide(BigDecimal.valueOf(100), BigDecimal.ONE.add(rs)))
                .setScale(4, Prices.ROUNDING);
    }

    /** MACD line, signal line and histogram. */
    public static MacdResult macd(List<BigDecimal> closes, int fastPeriod, int slowPeriod, int signalPeriod) {
        requirePeriod(fastPeriod);
        requirePeriod(slowPeriod);
        requirePeriod(signalPeriod);
        if (fastPeriod >= slowPeriod) {
            throw new IllegalArgumentException("fastPeriod must be smaller than slowPeriod");
        }
        List<BigDecimal> fast = ema(closes, fastPeriod);
        List<BigDecimal> slow = ema(closes, slowPeriod);
        List<BigDecimal> macdLine = nullList(closes.size());
        List<BigDecimal> defined = new ArrayList<>();
        int firstDefined = -1;
        for (int i = 0; i < closes.size(); i++) {
            if (fast.get(i) != null && slow.get(i) != null) {
                BigDecimal value = fast.get(i).subtract(slow.get(i));
                macdLine.set(i, value);
                if (firstDefined < 0) {
                    firstDefined = i;
                }
                defined.add(value);
            }
        }
        List<BigDecimal> signal = nullList(closes.size());
        List<BigDecimal> histogram = nullList(closes.size());
        if (firstDefined >= 0) {
            List<BigDecimal> signalDefined = ema(defined, signalPeriod);
            for (int i = 0; i < signalDefined.size(); i++) {
                BigDecimal value = signalDefined.get(i);
                if (value != null) {
                    int idx = firstDefined + i;
                    signal.set(idx, value);
                    histogram.set(idx, macdLine.get(idx).subtract(value));
                }
            }
        }
        return new MacdResult(macdLine, signal, histogram);
    }

    /** Wilder's Average True Range. */
    public static List<BigDecimal> atr(CandleSeries series, int period) {
        requirePeriod(period);
        List<Candle> candles = series.candles();
        List<BigDecimal> out = nullList(candles.size());
        if (candles.size() < period) {
            return out;
        }
        List<BigDecimal> trueRanges = trueRanges(candles);
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < period; i++) {
            sum = sum.add(trueRanges.get(i));
        }
        BigDecimal previous = Prices.divide(sum, BigDecimal.valueOf(period));
        out.set(period - 1, previous);
        BigDecimal p = BigDecimal.valueOf(period);
        for (int i = period; i < candles.size(); i++) {
            previous = Prices.divide(previous.multiply(p.subtract(BigDecimal.ONE)).add(trueRanges.get(i)), p);
            out.set(i, previous);
        }
        return out;
    }

    /** True range per candle; the first candle uses high-low because no previous close exists. */
    public static List<BigDecimal> trueRanges(List<Candle> candles) {
        List<BigDecimal> out = new ArrayList<>(candles.size());
        for (int i = 0; i < candles.size(); i++) {
            Candle c = candles.get(i);
            if (i == 0) {
                out.add(c.range());
                continue;
            }
            BigDecimal prevClose = candles.get(i - 1).close();
            BigDecimal tr = c.range()
                    .max(c.high().subtract(prevClose).abs())
                    .max(c.low().subtract(prevClose).abs());
            out.add(tr);
        }
        return out;
    }

    /** Bollinger bands using a simple moving average and the population standard deviation. */
    public static BollingerBands bollingerBands(List<BigDecimal> closes, int period, BigDecimal stdDevMultiplier) {
        requirePeriod(period);
        List<BigDecimal> middle = sma(closes, period);
        List<BigDecimal> upper = nullList(closes.size());
        List<BigDecimal> lower = nullList(closes.size());
        for (int i = 0; i < closes.size(); i++) {
            BigDecimal mean = middle.get(i);
            if (mean == null) {
                continue;
            }
            BigDecimal variance = BigDecimal.ZERO;
            for (int j = i - period + 1; j <= i; j++) {
                BigDecimal diff = closes.get(j).subtract(mean);
                variance = variance.add(diff.multiply(diff));
            }
            BigDecimal stdDev = sqrt(Prices.divide(variance, BigDecimal.valueOf(period)));
            BigDecimal offset = stdDev.multiply(stdDevMultiplier);
            upper.set(i, mean.add(offset));
            lower.set(i, mean.subtract(offset));
        }
        return new BollingerBands(middle, upper, lower);
    }

    /**
     * Session anchored VWAP. The cumulative sums restart on every new session date in the
     * exchange time zone, which is how intraday traders read VWAP.
     */
    public static List<BigDecimal> vwap(CandleSeries series, ZoneId sessionZone) {
        List<Candle> candles = series.candles();
        List<BigDecimal> out = nullList(candles.size());
        LocalDate currentSession = null;
        BigDecimal cumulativePv = BigDecimal.ZERO;
        BigDecimal cumulativeVolume = BigDecimal.ZERO;
        for (int i = 0; i < candles.size(); i++) {
            Candle candle = candles.get(i);
            LocalDate session = candle.openTime().atZone(sessionZone).toLocalDate();
            if (!session.equals(currentSession)) {
                currentSession = session;
                cumulativePv = BigDecimal.ZERO;
                cumulativeVolume = BigDecimal.ZERO;
            }
            cumulativePv = cumulativePv.add(candle.typicalPrice().multiply(candle.volume()));
            cumulativeVolume = cumulativeVolume.add(candle.volume());
            if (cumulativeVolume.signum() > 0) {
                out.set(i, Prices.divide(cumulativePv, cumulativeVolume));
            }
        }
        return out;
    }

    /**
     * Relative volume: the volume of the current candle divided by the average volume of the
     * {@code period} candles that came before it. The current candle is deliberately excluded
     * from the average so the ratio is not diluted by its own volume.
     */
    public static List<BigDecimal> relativeVolume(List<BigDecimal> volumes, int period) {
        requirePeriod(period);
        List<BigDecimal> out = nullList(volumes.size());
        for (int i = period; i < volumes.size(); i++) {
            BigDecimal sum = BigDecimal.ZERO;
            for (int j = i - period; j < i; j++) {
                sum = sum.add(volumes.get(j));
            }
            if (sum.signum() == 0) {
                continue;
            }
            BigDecimal average = Prices.divide(sum, BigDecimal.valueOf(period));
            out.set(i, Prices.divide(volumes.get(i), average).setScale(4, Prices.ROUNDING));
        }
        return out;
    }

    /**
     * High/low/close of the session preceding the session of the last candle. Previous day
     * levels are among the most watched intraday reference points.
     */
    public static PreviousSessionLevels previousSessionLevels(CandleSeries series, ZoneId sessionZone) {
        List<Candle> candles = series.candles();
        if (candles.isEmpty()) {
            return null;
        }
        LocalDate lastSession = candles.get(candles.size() - 1).openTime().atZone(sessionZone).toLocalDate();
        LocalDate previousSession = candles.stream()
                .map(c -> c.openTime().atZone(sessionZone).toLocalDate())
                .filter(d -> d.isBefore(lastSession))
                .max(Comparator.naturalOrder())
                .orElse(null);
        if (previousSession == null) {
            return null;
        }
        BigDecimal high = null;
        BigDecimal low = null;
        BigDecimal close = null;
        for (Candle candle : candles) {
            if (!candle.openTime().atZone(sessionZone).toLocalDate().equals(previousSession)) {
                continue;
            }
            high = high == null ? candle.high() : high.max(candle.high());
            low = low == null ? candle.low() : low.min(candle.low());
            close = candle.close();
        }
        return new PreviousSessionLevels(previousSession, high, low, close);
    }

    /**
     * Swing based support and resistance levels. A pivot high is a candle whose high is the
     * highest within {@code lookback} candles on both sides; support uses the mirror rule.
     */
    public static SupportResistance supportResistance(CandleSeries series, int lookback, int maxLevels) {
        requirePeriod(lookback);
        List<Candle> candles = series.candles();
        List<BigDecimal> resistance = new ArrayList<>();
        List<BigDecimal> support = new ArrayList<>();
        for (int i = lookback; i < candles.size() - lookback; i++) {
            boolean pivotHigh = true;
            boolean pivotLow = true;
            for (int j = i - lookback; j <= i + lookback; j++) {
                if (j == i) {
                    continue;
                }
                if (candles.get(j).high().compareTo(candles.get(i).high()) >= 0) {
                    pivotHigh = false;
                }
                if (candles.get(j).low().compareTo(candles.get(i).low()) <= 0) {
                    pivotLow = false;
                }
            }
            if (pivotHigh) {
                resistance.add(candles.get(i).high());
            }
            if (pivotLow) {
                support.add(candles.get(i).low());
            }
        }
        return new SupportResistance(lastN(support, maxLevels), lastN(resistance, maxLevels));
    }

    /**
     * Standard deviation of simple returns over the last {@code period} candles, expressed in
     * percent. This is a plain historical volatility estimate, not an annualised figure.
     */
    public static BigDecimal historicalVolatilityPercent(List<BigDecimal> closes, int period) {
        requirePeriod(period);
        if (closes.size() < period + 1) {
            return null;
        }
        List<BigDecimal> returns = new ArrayList<>();
        for (int i = closes.size() - period; i < closes.size(); i++) {
            BigDecimal previous = closes.get(i - 1);
            if (previous.signum() == 0) {
                continue;
            }
            returns.add(Prices.divide(closes.get(i).subtract(previous), previous));
        }
        if (returns.isEmpty()) {
            return null;
        }
        BigDecimal mean = BigDecimal.ZERO;
        for (BigDecimal r : returns) {
            mean = mean.add(r);
        }
        mean = Prices.divide(mean, BigDecimal.valueOf(returns.size()));
        BigDecimal variance = BigDecimal.ZERO;
        for (BigDecimal r : returns) {
            BigDecimal diff = r.subtract(mean);
            variance = variance.add(diff.multiply(diff));
        }
        variance = Prices.divide(variance, BigDecimal.valueOf(returns.size()));
        return sqrt(variance).multiply(BigDecimal.valueOf(100)).setScale(4, Prices.ROUNDING);
    }

    /** Babylonian square root for {@link BigDecimal} values. */
    public static BigDecimal sqrt(BigDecimal value) {
        if (value.signum() <= 0) {
            return BigDecimal.ZERO.setScale(Prices.SCALE, Prices.ROUNDING);
        }
        BigDecimal guess = BigDecimal.valueOf(Math.sqrt(value.doubleValue()));
        if (guess.signum() == 0) {
            guess = BigDecimal.ONE;
        }
        for (int i = 0; i < 12; i++) {
            guess = guess.add(Prices.divide(value, guess))
                    .divide(BigDecimal.valueOf(2), Prices.SCALE, Prices.ROUNDING);
        }
        return guess;
    }

    private static List<BigDecimal> lastN(List<BigDecimal> values, int n) {
        if (values.size() <= n) {
            return List.copyOf(values);
        }
        return List.copyOf(values.subList(values.size() - n, values.size()));
    }

    private static List<BigDecimal> nullList(int size) {
        List<BigDecimal> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(null);
        }
        return list;
    }

    private static void requirePeriod(int period) {
        if (period <= 0) {
            throw new IllegalArgumentException("period must be > 0");
        }
    }
}
