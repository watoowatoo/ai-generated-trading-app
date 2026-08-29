package com.tradingcockpit.domain.backtest;

import com.tradingcockpit.domain.broker.ExecutionModel;
import com.tradingcockpit.domain.broker.ExecutionSettings;
import com.tradingcockpit.domain.broker.OrderSide;
import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.DataQuality;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.domain.risk.InvalidTradePlanException;
import com.tradingcockpit.domain.risk.TradePlan;
import com.tradingcockpit.domain.risk.TradePlanCalculator;
import com.tradingcockpit.domain.risk.TradePlanRequest;
import com.tradingcockpit.domain.strategy.MarketContext;
import com.tradingcockpit.domain.strategy.TradingSignal;
import com.tradingcockpit.domain.strategy.TradingStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Event driven backtesting engine for day-trading strategies.
 *
 * <p>Three design rules keep the simulation honest:</p>
 * <ol>
 *   <li><b>No look-ahead.</b> A strategy is evaluated on the bar that has just closed and
 *       only ever receives {@code series.upTo(i)}. An entry produced on bar {@code i} is
 *       filled at the open of bar {@code i + 1}, never at the close of the signal bar.</li>
 *   <li><b>Pessimistic intrabar assumption.</b> When both stop and target are inside the same
 *       candle the stop is assumed to be hit first, because the tick sequence inside the bar
 *       is unknown.</li>
 *   <li><b>Costs always apply.</b> Fees and slippage are charged on entry and on exit.</li>
 * </ol>
 *
 * <p>Positions are flat at the end of every session, matching the day-trading style.</p>
 */
public class BacktestEngine {

    private final TradePlanCalculator tradePlanCalculator;

    public BacktestEngine(TradePlanCalculator tradePlanCalculator) {
        this.tradePlanCalculator = tradePlanCalculator;
    }

    public BacktestResult run(BacktestRequest request, TradingStrategy strategy) {
        CandleSeries series = request.series();
        ExecutionSettings settings = request.executionSettings();
        List<BacktestTrade> trades = new ArrayList<>();
        List<EquityPoint> equityCurve = new ArrayList<>();

        BigDecimal equity = request.startingCapital();
        if (!series.isEmpty()) {
            equityCurve.add(new EquityPoint(series.get(0).openTime(), Prices.money(equity)));
        }

        OpenTrade openTrade = null;
        TradingSignal pendingSignal = null;
        int warmup = Math.max(request.warmupBars(), 1);

        for (int i = warmup; i < series.size(); i++) {
            Candle candle = series.get(i);
            LocalDate session = sessionOf(series, i, request);
            boolean lastBarOfSession = isLastBarOfSession(series, i, request);

            // 1. A signal from the previous bar is filled at this bar's open.
            if (openTrade == null && pendingSignal != null) {
                openTrade = openPosition(pendingSignal, candle, equity, request, settings);
                pendingSignal = null;
            }

            // 2. Manage an open position on this bar.
            if (openTrade != null) {
                ExecutionModel.BracketExit bracketExit = ExecutionModel.bracketExit(
                        openTrade.side, openTrade.stopLoss, openTrade.takeProfit,
                        candle.open(), candle.high(), candle.low());
                BigDecimal exitPrice = bracketExit == null ? null : bracketExit.price();
                String exitReason = bracketExit == null ? null : bracketExit.reason();
                if (exitPrice == null && lastBarOfSession && request.closeAtSessionEnd()) {
                    exitPrice = candle.close();
                    exitReason = "SESSION_END";
                }
                if (exitPrice != null) {
                    BacktestTrade trade = closePosition(openTrade, exitPrice, candle, settings, exitReason);
                    trades.add(trade);
                    equity = equity.add(trade.pnl());
                    equityCurve.add(new EquityPoint(candleCloseTime(series, i), Prices.money(equity)));
                    openTrade = null;
                }
            }

            // 3. Look for a new setup on the closed bar (day trades are not opened at the very
            //    end of a session because they could not be managed afterwards).
            if (openTrade == null && !lastBarOfSession && session != null) {
                MarketContext context = MarketContext.of(series.upTo(i), request.sessionZone(), DataQuality.SIMULATED);
                Optional<TradingSignal> signal = strategy.generateSignal(context);
                if (signal.isPresent()) {
                    pendingSignal = signal.get();
                }
            }
        }

        if (equityCurve.isEmpty()) {
            equityCurve.add(new EquityPoint(java.time.Instant.EPOCH, Prices.money(equity)));
        }
        return PerformanceMetrics.summarise(series.symbol(), strategy.getId(),
                request.startingCapital(), trades, equityCurve);
    }

    private OpenTrade openPosition(TradingSignal signal, Candle entryCandle, BigDecimal equity,
                                   BacktestRequest request, ExecutionSettings settings) {
        OrderSide orderSide = OrderSide.openingSideFor(signal.side());
        BigDecimal fillPrice = ExecutionModel.fillPrice(orderSide, entryCandle.open(), settings);

        // The stop and target of the signal were computed around the signal bar's close; they
        // are kept as absolute price levels so the risk of the trade does not silently change.
        TradePlan plan;
        try {
            plan = tradePlanCalculator.calculate(new TradePlanRequest(
                    equity,
                    request.riskPerTradePercent(),
                    signal.side(),
                    fillPrice,
                    signal.stopLoss(),
                    signal.takeProfit(),
                    settings.feePerTrade(),
                    settings.feePercent(),
                    BigDecimal.ZERO, // slippage is already contained in the fill price
                    request.allowFractional()));
        } catch (InvalidTradePlanException e) {
            // The gap between the signal bar and the fill invalidated the plan (for example the
            // open is already beyond the stop). Skipping the trade is the honest behaviour.
            return null;
        }
        if (plan.positionSize().signum() <= 0 || !plan.sufficientCapital()) {
            return null;
        }

        BigDecimal entryFee = ExecutionModel.fee(plan.positionSize(), fillPrice, settings);
        return new OpenTrade(signal.symbol(), signal.side(), signal.strategyId(), entryCandle.openTime(),
                fillPrice, plan.positionSize(), signal.stopLoss(), signal.takeProfit(),
                plan.maximumLoss(), entryFee);
    }

    private BacktestTrade closePosition(OpenTrade openTrade, BigDecimal exitReference, Candle exitCandle,
                                        ExecutionSettings settings, String exitReason) {
        OrderSide closingSide = openTrade.side == Side.LONG ? OrderSide.SELL : OrderSide.BUY;
        BigDecimal exitPrice = "SESSION_END".equals(exitReason)
                ? ExecutionModel.fillPrice(closingSide, exitReference, settings)
                : exitReference; // stop and limit levels fill at their price in this model
        BigDecimal exitFee = ExecutionModel.fee(openTrade.quantity, exitPrice, settings);
        BigDecimal totalFees = openTrade.entryFee.add(exitFee);
        BigDecimal pnl = ExecutionModel.realisedPnl(openTrade.side, openTrade.entryPrice, exitPrice,
                openTrade.quantity, totalFees);
        BigDecimal rMultiple = ExecutionModel.rMultiple(pnl, openTrade.plannedRiskAmount);
        return new BacktestTrade(openTrade.symbol, openTrade.side, openTrade.strategyId, openTrade.entryTime,
                Prices.money(openTrade.entryPrice), exitCandle.openTime(), Prices.money(exitPrice),
                openTrade.quantity, openTrade.stopLoss, openTrade.takeProfit,
                openTrade.plannedRiskAmount, Prices.money(totalFees), pnl, rMultiple, exitReason);
    }

    private LocalDate sessionOf(CandleSeries series, int index, BacktestRequest request) {
        return series.get(index).openTime().atZone(request.sessionZone()).toLocalDate();
    }

    private boolean isLastBarOfSession(CandleSeries series, int index, BacktestRequest request) {
        if (index == series.size() - 1) {
            return true;
        }
        return !sessionOf(series, index, request).equals(sessionOf(series, index + 1, request));
    }

    private java.time.Instant candleCloseTime(CandleSeries series, int index) {
        return series.get(index).openTime().plus(series.timeframe().duration());
    }

    /** Mutable state of the position currently held by the simulation. */
    private static final class OpenTrade {
        private final String symbol;
        private final Side side;
        private final String strategyId;
        private final java.time.Instant entryTime;
        private final BigDecimal entryPrice;
        private final BigDecimal quantity;
        private final BigDecimal stopLoss;
        private final BigDecimal takeProfit;
        private final BigDecimal plannedRiskAmount;
        private final BigDecimal entryFee;

        private OpenTrade(String symbol, Side side, String strategyId, java.time.Instant entryTime,
                          BigDecimal entryPrice, BigDecimal quantity, BigDecimal stopLoss, BigDecimal takeProfit,
                          BigDecimal plannedRiskAmount, BigDecimal entryFee) {
            this.symbol = symbol;
            this.side = side;
            this.strategyId = strategyId;
            this.entryTime = entryTime;
            this.entryPrice = entryPrice;
            this.quantity = quantity;
            this.stopLoss = stopLoss;
            this.takeProfit = takeProfit;
            this.plannedRiskAmount = plannedRiskAmount;
            this.entryFee = entryFee;
        }
    }
}
