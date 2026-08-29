package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Prices;

import java.math.BigDecimal;

/**
 * Simple, transparent market regime classification.
 *
 * <p>The rules are intentionally easy to explain to a beginner:</p>
 * <ul>
 *   <li>Volatility is measured as ATR relative to price. Above 2% of price is treated as a
 *       high volatility regime, below 0.4% as a low volatility regime.</li>
 *   <li>Trend is measured by the distance between the fast and slow moving average relative
 *       to ATR. When the averages are separated by more than one ATR and price agrees with
 *       them, the market is classified as trending.</li>
 *   <li>Everything else is treated as sideways.</li>
 * </ul>
 *
 * <p>This is a heuristic, not a prediction of what the market will do next.</p>
 */
public final class MarketRegimeDetector {

    private static final BigDecimal HIGH_VOLATILITY_ATR_PERCENT = BigDecimal.valueOf(2.0);
    private static final BigDecimal LOW_VOLATILITY_ATR_PERCENT = BigDecimal.valueOf(0.4);

    private MarketRegimeDetector() {
    }

    public static MarketRegime detect(CandleSeries series, IndicatorSnapshot indicators) {
        if (series.size() < IndicatorSnapshot.EMA_SLOW + 1
                || indicators.atr() == null
                || indicators.emaFast() == null
                || indicators.emaSlow() == null
                || indicators.close().signum() <= 0) {
            return MarketRegime.UNKNOWN;
        }

        BigDecimal atrPercent = Prices.divide(indicators.atr(), indicators.close())
                .multiply(BigDecimal.valueOf(100));
        if (atrPercent.compareTo(HIGH_VOLATILITY_ATR_PERCENT) > 0) {
            return MarketRegime.HIGH_VOLATILITY;
        }

        BigDecimal separation = indicators.emaFast().subtract(indicators.emaSlow());
        boolean trendStrong = separation.abs().compareTo(indicators.atr()) > 0;
        if (trendStrong && separation.signum() > 0 && indicators.close().compareTo(indicators.emaSlow()) > 0) {
            return MarketRegime.TRENDING_UP;
        }
        if (trendStrong && separation.signum() < 0 && indicators.close().compareTo(indicators.emaSlow()) < 0) {
            return MarketRegime.TRENDING_DOWN;
        }

        if (atrPercent.compareTo(LOW_VOLATILITY_ATR_PERCENT) < 0) {
            return MarketRegime.LOW_VOLATILITY;
        }
        return MarketRegime.SIDEWAYS;
    }

    /** Human readable explanation of the current regime, shown next to the regime badge. */
    public static String explain(MarketRegime regime) {
        return switch (regime) {
            case TRENDING_UP -> "Price is above its moving averages and they are separated by more than one ATR.";
            case TRENDING_DOWN -> "Price is below its moving averages and they are separated by more than one ATR.";
            case SIDEWAYS -> "No clear directional bias: moving averages are close together.";
            case HIGH_VOLATILITY -> "Average true range is large relative to price. Stops need more room and risk per share is higher.";
            case LOW_VOLATILITY -> "Average true range is small relative to price. Moves may be limited and breakouts can fail.";
            case UNKNOWN -> "Not enough history to classify the market. Treat any setup with extra caution.";
        };
    }

    /** Exposed for tests and diagnostics. */
    public static BigDecimal atrPercent(BigDecimal atr, BigDecimal close) {
        if (atr == null || close == null || close.signum() == 0) {
            return null;
        }
        return Prices.divide(atr, close).multiply(BigDecimal.valueOf(100)).setScale(4, Prices.ROUNDING);
    }
}
