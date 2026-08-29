package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.risk.RiskDecision;
import com.tradingcockpit.domain.risk.RiskEngine;
import com.tradingcockpit.domain.risk.RiskLimits;
import com.tradingcockpit.domain.risk.RiskState;
import com.tradingcockpit.domain.risk.TradePlan;
import com.tradingcockpit.infrastructure.persistence.entity.RiskLimitEntity;
import com.tradingcockpit.infrastructure.persistence.entity.TradeEntity;
import com.tradingcockpit.infrastructure.persistence.repository.RiskLimitRepository;
import com.tradingcockpit.infrastructure.persistence.repository.TradeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Applies the user's own risk rules. Every simulated order passes through this service, so the
 * risk limits cannot be bypassed from the API.
 */
@Service
public class RiskService {

    private final RiskLimitRepository riskLimitRepository;
    private final TradeRepository tradeRepository;
    private final PortfolioService portfolioService;
    private final MarketDataService marketDataService;
    private final RiskEngine riskEngine;
    private final Clock clock;

    public RiskService(RiskLimitRepository riskLimitRepository,
                       TradeRepository tradeRepository,
                       PortfolioService portfolioService,
                       MarketDataService marketDataService,
                       RiskEngine riskEngine,
                       Clock clock) {
        this.riskLimitRepository = riskLimitRepository;
        this.tradeRepository = tradeRepository;
        this.portfolioService = portfolioService;
        this.marketDataService = marketDataService;
        this.riskEngine = riskEngine;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RiskLimitEntity requireLimits(Long userId) {
        return riskLimitRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("No risk limits configured"));
    }

    @Transactional
    public RiskLimitEntity updateLimits(Long userId, RiskLimits limits) {
        RiskLimitEntity entity = requireLimits(userId);
        entity.setMaxRiskPerTradePercent(limits.maxRiskPerTradePercent());
        entity.setMaxDailyLossAmount(limits.maxDailyLossAmount());
        entity.setMaxTradesPerDay(limits.maxTradesPerDay());
        entity.setMaxPositionValue(limits.maxPositionValue());
        entity.setMaxPortfolioExposurePercent(limits.maxPortfolioExposurePercent());
        entity.setMaxConsecutiveLosses(limits.maxConsecutiveLosses());
        entity.setMinRiskRewardRatio(limits.minRiskRewardRatio());
        entity.setMaxDrawdownPercent(limits.maxDrawdownPercent());
        entity.setSessionStart(limits.sessionStart());
        entity.setSessionEnd(limits.sessionEnd());
        entity.setTradeCooldownMinutes(limits.tradeCooldownMinutes());
        entity.setUpdatedAt(clock.instant());
        return riskLimitRepository.save(entity);
    }

    public RiskLimits toDomain(RiskLimitEntity entity) {
        return new RiskLimits(
                entity.getMaxRiskPerTradePercent(),
                entity.getMaxDailyLossAmount(),
                entity.getMaxTradesPerDay(),
                entity.getMaxPositionValue(),
                entity.getMaxPortfolioExposurePercent(),
                entity.getMaxConsecutiveLosses(),
                entity.getMinRiskRewardRatio(),
                entity.getMaxDrawdownPercent(),
                entity.getSessionStart(),
                entity.getSessionEnd(),
                entity.getTradeCooldownMinutes());
    }

    /** Builds the account state the risk engine reasons about from today's realised trades. */
    @Transactional(readOnly = true)
    public RiskState currentState(Long userId) {
        PortfolioService.AccountSnapshot snapshot = portfolioService.snapshot(userId);
        ZoneId zone = marketDataService.sessionZone();
        Instant now = clock.instant();
        LocalDate today = now.atZone(zone).toLocalDate();
        Instant dayStart = today.atStartOfDay(zone).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant();

        List<TradeEntity> todayTrades =
                tradeRepository.findByUserIdAndClosedAtBetweenOrderByClosedAtAsc(userId, dayStart, dayEnd);
        BigDecimal realisedToday = todayTrades.stream()
                .map(TradeEntity::getPnl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<TradeEntity> history = tradeRepository.findByUserIdOrderByClosedAtDesc(userId);
        int consecutiveLosses = 0;
        for (TradeEntity trade : history) {
            if (trade.getPnl().signum() < 0) {
                consecutiveLosses++;
            } else {
                break;
            }
        }
        Instant lastTradeAt = history.isEmpty() ? null : history.get(0).getClosedAt();
        int tradesToday = todayTrades.size() + snapshot.positions().size();

        return new RiskState(
                snapshot.equity(),
                snapshot.portfolio().getPeakEquity(),
                realisedToday,
                snapshot.exposure(),
                tradesToday,
                consecutiveLosses,
                lastTradeAt,
                marketDataService.sessionOpen(),
                now);
    }

    @Transactional(readOnly = true)
    public RiskDecision validate(Long userId, TradePlan plan) {
        return riskEngine.validateTrade(plan, toDomain(requireLimits(userId)), currentState(userId));
    }
}
