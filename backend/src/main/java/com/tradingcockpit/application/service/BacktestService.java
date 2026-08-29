package com.tradingcockpit.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tradingcockpit.domain.backtest.BacktestEngine;
import com.tradingcockpit.domain.backtest.BacktestRequest;
import com.tradingcockpit.domain.backtest.BacktestResult;
import com.tradingcockpit.domain.broker.ExecutionSettings;
import com.tradingcockpit.domain.model.Candle;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.Timeframe;
import com.tradingcockpit.domain.strategy.TradingStrategy;
import com.tradingcockpit.infrastructure.persistence.entity.BacktestEntity;
import com.tradingcockpit.infrastructure.persistence.repository.BacktestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Runs backtests and stores their results.
 *
 * <p>Every run is split into an in-sample and an out-of-sample part. The in-sample part is
 * where a strategy would be studied or tuned; the out-of-sample part is data the strategy was
 * never looked at on. Reporting both makes it visible when a strategy only works on the data it
 * was chosen for.</p>
 */
@Service
public class BacktestService {

    /** Share of the period used as in-sample data. */
    private static final BigDecimal IN_SAMPLE_SHARE = BigDecimal.valueOf(0.7);
    private static final int WARMUP_BARS = 60;

    private final BacktestEngine engine;
    private final BacktestRepository repository;
    private final MarketDataService marketDataService;
    private final StrategyCatalogService strategyCatalog;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public BacktestService(BacktestEngine engine,
                           BacktestRepository repository,
                           MarketDataService marketDataService,
                           StrategyCatalogService strategyCatalog,
                           ObjectMapper objectMapper,
                           Clock clock) {
        this.engine = engine;
        this.repository = repository;
        this.marketDataService = marketDataService;
        this.strategyCatalog = strategyCatalog;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public Run run(Long userId, Command command) {
        TradingStrategy strategy = strategyCatalog.require(command.strategyId());
        ZoneId zone = marketDataService.sessionZone();
        Instant from = command.fromDate().atStartOfDay(zone).toInstant();
        Instant to = command.toDate().plusDays(1).atStartOfDay(zone).toInstant();
        CandleSeries series = marketDataService.getCandles(command.symbol(), command.timeframe(), from, to);
        if (series.size() <= WARMUP_BARS + 10) {
            throw new BusinessRuleException(
                    "Not enough historical data for this period and timeframe to run a meaningful backtest.");
        }

        ExecutionSettings settings = new ExecutionSettings(command.feePerTrade(), command.feePercent(),
                command.slippagePercent());
        BacktestResult full = execute(series, command, settings, strategy, zone);

        int splitIndex = IN_SAMPLE_SHARE.multiply(BigDecimal.valueOf(series.size())).intValue();
        BacktestResult inSample = null;
        BacktestResult outOfSample = null;
        if (splitIndex > WARMUP_BARS + 10 && series.size() - splitIndex > WARMUP_BARS + 10) {
            inSample = execute(sub(series, 0, splitIndex), command, settings, strategy, zone);
            outOfSample = execute(sub(series, splitIndex, series.size()), command, settings, strategy, zone);
        }

        Run run = new Run(full, inSample, outOfSample, BacktestResult.DISCLAIMER);
        BacktestEntity entity = new BacktestEntity();
        entity.setUserId(userId);
        entity.setSymbol(command.symbol().toUpperCase());
        entity.setTimeframe(command.timeframe().name());
        entity.setStrategyId(command.strategyId());
        entity.setFromDate(command.fromDate());
        entity.setToDate(command.toDate());
        entity.setStartingCapital(command.startingCapital());
        entity.setRiskPerTradePercent(command.riskPerTradePercent());
        entity.setFeePerTrade(settings.feePerTrade());
        entity.setFeePercent(settings.feePercent());
        entity.setSlippagePercent(settings.slippagePercent());
        entity.setNetPnl(full.netPnl());
        entity.setTotalTrades(full.totalTrades());
        entity.setWinRatePercent(full.winRatePercent());
        entity.setResultJson(toJson(run));
        entity.setCreatedAt(clock.instant());
        repository.save(entity);
        return run.withId(entity.getId());
    }

    private BacktestResult execute(CandleSeries series, Command command, ExecutionSettings settings,
                                   TradingStrategy strategy, ZoneId zone) {
        return engine.run(new BacktestRequest(
                series,
                command.startingCapital(),
                command.riskPerTradePercent(),
                settings,
                zone,
                WARMUP_BARS,
                command.allowFractional(),
                true), strategy);
    }

    private CandleSeries sub(CandleSeries series, int fromIndex, int toIndex) {
        List<Candle> candles = series.candles().subList(fromIndex, toIndex);
        return new CandleSeries(series.symbol(), series.timeframe(), candles);
    }

    @Transactional(readOnly = true)
    public List<BacktestEntity> history(Long userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public BacktestEntity require(Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Backtest not found"));
    }

    private String toJson(Run run) {
        try {
            return objectMapper.writeValueAsString(run);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialise backtest result", e);
        }
    }

    /** Parameters of a backtest run. */
    public record Command(String symbol,
                          Timeframe timeframe,
                          String strategyId,
                          LocalDate fromDate,
                          LocalDate toDate,
                          BigDecimal startingCapital,
                          BigDecimal riskPerTradePercent,
                          BigDecimal feePerTrade,
                          BigDecimal feePercent,
                          BigDecimal slippagePercent,
                          boolean allowFractional) {
    }

    /**
     * Full period result plus the in-sample / out-of-sample split.
     *
     * @param outOfSample result on data that was not used to select the strategy; {@code null}
     *                    when the period is too short to split
     */
    public record Run(Long id,
                      BacktestResult full,
                      BacktestResult inSample,
                      BacktestResult outOfSample,
                      String disclaimer) {

        public Run(BacktestResult full, BacktestResult inSample, BacktestResult outOfSample, String disclaimer) {
            this(null, full, inSample, outOfSample, disclaimer);
        }

        public Run withId(Long id) {
            return new Run(id, full, inSample, outOfSample, disclaimer);
        }
    }
}
