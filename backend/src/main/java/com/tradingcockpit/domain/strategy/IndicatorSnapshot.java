package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.indicator.BollingerBands;
import com.tradingcockpit.domain.indicator.Indicators;
import com.tradingcockpit.domain.indicator.MacdResult;
import com.tradingcockpit.domain.indicator.PreviousSessionLevels;
import com.tradingcockpit.domain.indicator.SupportResistance;
import com.tradingcockpit.domain.model.CandleSeries;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;

/**
 * All indicator values a strategy needs, evaluated at the last candle of the series.
 *
 * <p>Values may be {@code null} when there is not enough history; strategies must handle that
 * instead of guessing, because inventing indicator values would fabricate trade signals.</p>
 */
public record IndicatorSnapshot(
        BigDecimal close,
        BigDecimal previousClose,
        BigDecimal emaFast,
        BigDecimal emaFastPrevious,
        BigDecimal emaSlow,
        BigDecimal emaSlowPrevious,
        BigDecimal sma50,
        BigDecimal vwap,
        BigDecimal vwapPrevious,
        BigDecimal rsi,
        BigDecimal rsiPrevious,
        BigDecimal macd,
        BigDecimal macdSignal,
        BigDecimal macdHistogram,
        BigDecimal macdHistogramPrevious,
        BigDecimal atr,
        BigDecimal bollingerUpper,
        BigDecimal bollingerMiddle,
        BigDecimal bollingerLower,
        BigDecimal relativeVolume,
        BigDecimal volume,
        BigDecimal volatilityPercent,
        BigDecimal previousSessionHigh,
        BigDecimal previousSessionLow,
        BigDecimal recentHigh,
        BigDecimal recentLow,
        List<BigDecimal> support,
        List<BigDecimal> resistance
) {

    public static final int EMA_FAST = 9;
    public static final int EMA_SLOW = 21;
    public static final int SMA_SLOW = 50;
    public static final int RSI_PERIOD = 14;
    public static final int ATR_PERIOD = 14;
    public static final int BOLLINGER_PERIOD = 20;
    public static final int RELATIVE_VOLUME_PERIOD = 20;
    public static final int RANGE_LOOKBACK = 20;

    public static IndicatorSnapshot from(CandleSeries series, ZoneId sessionZone) {
        int last = series.size() - 1;
        if (last < 0) {
            throw new IllegalArgumentException("Cannot compute indicators on an empty series");
        }
        List<BigDecimal> closes = series.closes();
        List<BigDecimal> emaFast = Indicators.ema(closes, EMA_FAST);
        List<BigDecimal> emaSlow = Indicators.ema(closes, EMA_SLOW);
        List<BigDecimal> sma50 = Indicators.sma(closes, SMA_SLOW);
        List<BigDecimal> vwap = Indicators.vwap(series, sessionZone);
        List<BigDecimal> rsi = Indicators.rsi(closes, RSI_PERIOD);
        MacdResult macd = Indicators.macd(closes, 12, 26, 9);
        List<BigDecimal> atr = Indicators.atr(series, ATR_PERIOD);
        BollingerBands bands = Indicators.bollingerBands(closes, BOLLINGER_PERIOD, BigDecimal.valueOf(2));
        List<BigDecimal> relativeVolume = Indicators.relativeVolume(series.volumes(), RELATIVE_VOLUME_PERIOD);
        PreviousSessionLevels previousSession = Indicators.previousSessionLevels(series, sessionZone);
        SupportResistance levels = Indicators.supportResistance(series, 3, 3);

        int rangeFrom = Math.max(0, last - RANGE_LOOKBACK + 1);
        BigDecimal recentHigh = null;
        BigDecimal recentLow = null;
        for (int i = rangeFrom; i <= last; i++) {
            recentHigh = recentHigh == null ? series.get(i).high() : recentHigh.max(series.get(i).high());
            recentLow = recentLow == null ? series.get(i).low() : recentLow.min(series.get(i).low());
        }

        return new IndicatorSnapshot(
                closes.get(last),
                at(closes, last - 1),
                at(emaFast, last),
                at(emaFast, last - 1),
                at(emaSlow, last),
                at(emaSlow, last - 1),
                at(sma50, last),
                at(vwap, last),
                at(vwap, last - 1),
                at(rsi, last),
                at(rsi, last - 1),
                at(macd.macdLine(), last),
                at(macd.signalLine(), last),
                at(macd.histogram(), last),
                at(macd.histogram(), last - 1),
                at(atr, last),
                at(bands.upper(), last),
                at(bands.middle(), last),
                at(bands.lower(), last),
                at(relativeVolume, last),
                series.get(last).volume(),
                Indicators.historicalVolatilityPercent(closes, RANGE_LOOKBACK),
                previousSession == null ? null : previousSession.high(),
                previousSession == null ? null : previousSession.low(),
                recentHigh,
                recentLow,
                levels.support(),
                levels.resistance()
        );
    }

    private static BigDecimal at(List<BigDecimal> values, int index) {
        if (index < 0 || index >= values.size()) {
            return null;
        }
        return values.get(index);
    }
}
