package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.infrastructure.persistence.entity.JournalEntryEntity;
import com.tradingcockpit.infrastructure.persistence.entity.TradeEntity;
import com.tradingcockpit.infrastructure.persistence.repository.JournalEntryRepository;
import com.tradingcockpit.infrastructure.persistence.repository.TradeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Performance analytics over closed trades and the trading journal.
 *
 * <p>All numbers describe what already happened. They are a feedback tool for the trader's own
 * process and are not a forecast of future results.</p>
 */
@Service
public class AnalyticsService {

    private final TradeRepository tradeRepository;
    private final JournalEntryRepository journalRepository;
    private final RiskService riskService;
    private final PortfolioService portfolioService;
    private final MarketDataService marketDataService;

    public AnalyticsService(TradeRepository tradeRepository,
                            JournalEntryRepository journalRepository,
                            RiskService riskService,
                            PortfolioService portfolioService,
                            MarketDataService marketDataService) {
        this.tradeRepository = tradeRepository;
        this.journalRepository = journalRepository;
        this.riskService = riskService;
        this.portfolioService = portfolioService;
        this.marketDataService = marketDataService;
    }

    @Transactional(readOnly = true)
    public Analytics analytics(Long userId) {
        List<TradeEntity> trades = tradeRepository.findByUserIdOrderByClosedAtDesc(userId);
        ZoneId zone = marketDataService.sessionZone();
        Map<String, List<Group>> groups = new LinkedHashMap<>();
        groups.put("strategy", group(trades, trade ->
                trade.getStrategyId() == null ? "unspecified" : trade.getStrategyId()));
        groups.put("instrument", group(trades, TradeEntity::getSymbol));
        groups.put("side", group(trades, TradeEntity::getSide));
        groups.put("marketRegime", group(trades, trade ->
                trade.getMarketRegime() == null ? "UNKNOWN" : trade.getMarketRegime()));
        groups.put("hourOfDay", group(trades, trade ->
                String.format("%02d:00", trade.getOpenedAt().atZone(zone).getHour())));
        groups.put("dayOfWeek", group(trades, trade -> {
            DayOfWeek day = trade.getOpenedAt().atZone(zone).getDayOfWeek();
            return day.name().charAt(0) + day.name().substring(1).toLowerCase();
        }));
        groups.put("setup", groupBySetup(userId, trades));

        return new Analytics(summary(trades), groups, disciplineScore(userId, trades));
    }

    private List<Group> groupBySetup(Long userId, List<TradeEntity> trades) {
        Map<Long, String> setupByTrade = journalRepository.findByUserIdOrderByTradedAtDesc(userId).stream()
                .filter(entry -> entry.getTradeId() != null && entry.getSetup() != null)
                .collect(Collectors.toMap(JournalEntryEntity::getTradeId, JournalEntryEntity::getSetup,
                        (first, second) -> first));
        return group(trades, trade -> setupByTrade.getOrDefault(trade.getId(), "not journalled"));
    }

    private List<Group> group(List<TradeEntity> trades, Function<TradeEntity, String> classifier) {
        Map<String, List<TradeEntity>> grouped = trades.stream()
                .collect(Collectors.groupingBy(classifier, LinkedHashMap::new, Collectors.toList()));
        List<Group> result = new ArrayList<>();
        grouped.forEach((key, value) -> result.add(new Group(key, summary(value))));
        result.sort((a, b) -> b.summary().netPnl().compareTo(a.summary().netPnl()));
        return result;
    }

    private Summary summary(List<TradeEntity> trades) {
        if (trades.isEmpty()) {
            return new Summary(0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO);
        }
        int wins = 0;
        int losses = 0;
        BigDecimal netPnl = BigDecimal.ZERO;
        BigDecimal grossProfit = BigDecimal.ZERO;
        BigDecimal grossLoss = BigDecimal.ZERO;
        BigDecimal rSum = BigDecimal.ZERO;
        int rCount = 0;
        for (TradeEntity trade : trades) {
            netPnl = netPnl.add(trade.getPnl());
            if (trade.getPnl().signum() > 0) {
                wins++;
                grossProfit = grossProfit.add(trade.getPnl());
            } else if (trade.getPnl().signum() < 0) {
                losses++;
                grossLoss = grossLoss.add(trade.getPnl().abs());
            }
            if (trade.getRMultiple() != null) {
                rSum = rSum.add(trade.getRMultiple());
                rCount++;
            }
        }
        BigDecimal winRate = Prices.divide(BigDecimal.valueOf(wins).multiply(BigDecimal.valueOf(100)),
                BigDecimal.valueOf(trades.size())).setScale(2, Prices.ROUNDING);
        BigDecimal averageWin = wins == 0 ? BigDecimal.ZERO
                : Prices.money(Prices.divide(grossProfit, BigDecimal.valueOf(wins)));
        BigDecimal averageLoss = losses == 0 ? BigDecimal.ZERO
                : Prices.money(Prices.divide(grossLoss, BigDecimal.valueOf(losses)));
        // Profit factor is undefined without a losing trade; zero is reported instead of infinity.
        BigDecimal profitFactor = grossLoss.signum() == 0 ? BigDecimal.ZERO
                : Prices.divide(grossProfit, grossLoss).setScale(2, Prices.ROUNDING);
        BigDecimal averageR = rCount == 0 ? BigDecimal.ZERO
                : Prices.divide(rSum, BigDecimal.valueOf(rCount)).setScale(2, Prices.ROUNDING);
        BigDecimal expectancy = Prices.divide(netPnl, BigDecimal.valueOf(trades.size()))
                .setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
        return new Summary(trades.size(), wins, losses, winRate, Prices.money(netPnl), averageWin, averageLoss,
                profitFactor, averageR).withExpectancy(expectancy);
    }

    /**
     * Trading Discipline Score: how consistently the trader follows their own process.
     *
     * <p>This is explicitly <em>not</em> a profitability score. A trader can follow the process
     * perfectly and still lose money, and can break every rule and get lucky.</p>
     *
     * <p>Four equally weighted components, each scored out of 25:</p>
     * <ul>
     *   <li>every trade was planned (planned risk recorded before entry)</li>
     *   <li>every trade was journalled</li>
     *   <li>risk per trade stayed inside the configured limit</li>
     *   <li>the number of trades per day stayed inside the configured limit</li>
     * </ul>
     */
    private DisciplineScore disciplineScore(Long userId, List<TradeEntity> trades) {
        if (trades.isEmpty()) {
            return new DisciplineScore(null, List.of("No closed trades yet. The score appears after your first trade."));
        }
        var limits = riskService.toDomain(riskService.requireLimits(userId));
        ZoneId zone = marketDataService.sessionZone();
        Set<Long> journalledTrades = journalRepository.findByUserIdOrderByTradedAtDesc(userId).stream()
                .map(JournalEntryEntity::getTradeId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        long planned = trades.stream().filter(trade -> trade.getPlannedRiskAmount() != null
                && trade.getPlannedRiskAmount().signum() > 0).count();
        long journalled = trades.stream().filter(trade -> journalledTrades.contains(trade.getId())).count();
        // The equity at the time of each trade is not stored, so the current account equity is
        // used as the reference. A small tolerance absorbs fees and slippage.
        BigDecimal equity = portfolioService.snapshot(userId).equity();
        BigDecimal allowedRisk = equity.multiply(limits.maxRiskPerTradePercent())
                .divide(BigDecimal.valueOf(100), Prices.SCALE, Prices.ROUNDING)
                .multiply(BigDecimal.valueOf(1.05));
        long withinRisk = trades.stream()
                .filter(trade -> trade.getPlannedRiskAmount() != null
                        && trade.getPlannedRiskAmount().compareTo(allowedRisk) <= 0)
                .count();

        Map<java.time.LocalDate, Long> perDay = trades.stream()
                .collect(Collectors.groupingBy(trade -> trade.getOpenedAt().atZone(zone).toLocalDate(),
                        Collectors.counting()));
        long compliantDays = perDay.values().stream().filter(count -> count <= limits.maxTradesPerDay()).count();

        int total = trades.size();
        BigDecimal plannedScore = share(planned, total);
        BigDecimal journalScore = share(journalled, total);
        BigDecimal riskScore = share(withinRisk, total);
        BigDecimal dayScore = share(compliantDays, perDay.size());
        int score = plannedScore.add(journalScore).add(riskScore).add(dayScore).intValue();

        List<String> notes = new ArrayList<>();
        notes.add("This score measures adherence to your own rules, not profitability.");
        if (journalled < total) {
            notes.add((total - journalled) + " trade(s) have no journal entry yet.");
        }
        if (withinRisk < total) {
            notes.add((total - withinRisk) + " trade(s) risked more than your configured limit.");
        }
        if (compliantDays < perDay.size()) {
            notes.add((perDay.size() - compliantDays) + " day(s) exceeded your maximum number of trades: a classic "
                    + "sign of overtrading.");
        }
        return new DisciplineScore(score, notes);
    }

    private BigDecimal share(long numerator, long denominator) {
        if (denominator == 0) {
            return BigDecimal.valueOf(25);
        }
        return Prices.divide(BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(25)),
                BigDecimal.valueOf(denominator));
    }

    /** Aggregate statistics of a set of closed trades. */
    public record Summary(int trades,
                          int wins,
                          int losses,
                          BigDecimal winRatePercent,
                          BigDecimal netPnl,
                          BigDecimal averageWin,
                          BigDecimal averageLoss,
                          BigDecimal profitFactor,
                          BigDecimal averageRMultiple,
                          BigDecimal expectancyPerTrade) {

        public Summary(int trades, int wins, int losses, BigDecimal winRatePercent, BigDecimal netPnl,
                       BigDecimal averageWin, BigDecimal averageLoss, BigDecimal profitFactor,
                       BigDecimal averageRMultiple) {
            this(trades, wins, losses, winRatePercent, netPnl, averageWin, averageLoss, profitFactor,
                    averageRMultiple, BigDecimal.ZERO);
        }

        Summary withExpectancy(BigDecimal expectancy) {
            return new Summary(trades, wins, losses, winRatePercent, netPnl, averageWin, averageLoss, profitFactor,
                    averageRMultiple, expectancy);
        }
    }

    /** One bucket of a grouped analysis. */
    public record Group(String key, Summary summary) {
    }

    /** Process adherence score with the explanations behind it. */
    public record DisciplineScore(Integer score, List<String> notes) {
    }

    /** Complete analytics payload. */
    public record Analytics(Summary overall, Map<String, List<Group>> groups, DisciplineScore disciplineScore) {
    }
}
