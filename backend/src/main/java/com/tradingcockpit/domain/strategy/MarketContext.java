package com.tradingcockpit.domain.strategy;

import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.DataQuality;
import com.tradingcockpit.domain.model.MarketRegime;
import com.tradingcockpit.domain.model.Timeframe;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Everything a strategy is allowed to see at one point in time.
 *
 * <p>The series passed in must already be truncated at the evaluated candle. Strategies
 * therefore cannot look into the future, neither live nor during a backtest.</p>
 */
public final class MarketContext {

    private final CandleSeries series;
    private final ZoneId sessionZone;
    private final DataQuality dataQuality;
    private final IndicatorSnapshot indicators;
    private final MarketRegime regime;

    private MarketContext(CandleSeries series, ZoneId sessionZone, DataQuality dataQuality) {
        this.series = Objects.requireNonNull(series, "series");
        this.sessionZone = Objects.requireNonNull(sessionZone, "sessionZone");
        this.dataQuality = Objects.requireNonNull(dataQuality, "dataQuality");
        this.indicators = IndicatorSnapshot.from(series, sessionZone);
        this.regime = MarketRegimeDetector.detect(series, this.indicators);
    }

    public static MarketContext of(CandleSeries series, ZoneId sessionZone, DataQuality dataQuality) {
        return new MarketContext(series, sessionZone, dataQuality);
    }

    public String symbol() {
        return series.symbol();
    }

    public Timeframe timeframe() {
        return series.timeframe();
    }

    public CandleSeries series() {
        return series;
    }

    public ZoneId sessionZone() {
        return sessionZone;
    }

    public DataQuality dataQuality() {
        return dataQuality;
    }

    public IndicatorSnapshot indicators() {
        return indicators;
    }

    public MarketRegime regime() {
        return regime;
    }

    public BigDecimal lastPrice() {
        return series.last().close();
    }

    /** Close of the bar that has just completed; signals are always evaluated on closed bars. */
    public Instant timestamp() {
        return series.last().openTime().plus(series.timeframe().duration());
    }
}
