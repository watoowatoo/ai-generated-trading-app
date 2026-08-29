package com.tradingcockpit.domain.risk;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Snapshot of the account at the moment a trade is validated.
 *
 * @param equity              current account equity
 * @param peakEquity          highest equity ever reached, used for the drawdown check
 * @param realisedPnlToday    realised profit (positive) or loss (negative) for the day
 * @param openExposureValue   notional value of all currently open positions
 * @param tradesToday         number of trades already taken today
 * @param consecutiveLosses   current streak of losing trades
 * @param lastTradeAt         time of the last trade, used for the cooldown check
 * @param sessionOpen         whether the exchange session is currently open
 * @param now                 evaluation time
 */
public record RiskState(
        BigDecimal equity,
        BigDecimal peakEquity,
        BigDecimal realisedPnlToday,
        BigDecimal openExposureValue,
        int tradesToday,
        int consecutiveLosses,
        Instant lastTradeAt,
        boolean sessionOpen,
        Instant now
) {
}
