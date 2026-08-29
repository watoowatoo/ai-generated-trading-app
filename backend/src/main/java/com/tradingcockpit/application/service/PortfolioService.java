package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.broker.ExecutionModel;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.infrastructure.persistence.entity.PortfolioEntity;
import com.tradingcockpit.infrastructure.persistence.entity.PortfolioSnapshotEntity;
import com.tradingcockpit.infrastructure.persistence.entity.PositionEntity;
import com.tradingcockpit.infrastructure.persistence.repository.PortfolioRepository;
import com.tradingcockpit.infrastructure.persistence.repository.PortfolioSnapshotRepository;
import com.tradingcockpit.infrastructure.persistence.repository.PositionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cash and equity accounting of the simulated (paper) account.
 *
 * <p>Accounting model, deliberately simple and fully cash covered so a beginner can never
 * take on hidden leverage:</p>
 * <ul>
 *   <li>Opening a position debits the full notional plus the entry fee from cash. Short
 *       positions debit the same amount, which acts as fully funded margin.</li>
 *   <li>The value of an open position is {@code quantity * entryPrice + unrealisedPnl}. For a
 *       long position this is simply the market value; for a short position it is the funded
 *       margin plus the profit or loss.</li>
 *   <li>Closing a position credits that value back to cash minus the exit fee.</li>
 *   <li>Equity is cash plus the value of all open positions.</li>
 * </ul>
 */
@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;
    private final PortfolioSnapshotRepository snapshotRepository;
    private final MarketDataService marketDataService;
    private final Clock clock;

    public PortfolioService(PortfolioRepository portfolioRepository,
                            PositionRepository positionRepository,
                            PortfolioSnapshotRepository snapshotRepository,
                            MarketDataService marketDataService,
                            Clock clock) {
        this.portfolioRepository = portfolioRepository;
        this.positionRepository = positionRepository;
        this.snapshotRepository = snapshotRepository;
        this.marketDataService = marketDataService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PortfolioEntity requirePortfolio(Long userId) {
        return portfolioRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("No paper portfolio for this user"));
    }

    @Transactional(readOnly = true)
    public List<PositionEntity> openPositions(Long userId) {
        return positionRepository.findByUserIdAndStatus(userId, "OPEN");
    }

    /** Latest traded price used to mark open positions to market. */
    public BigDecimal markPrice(String symbol) {
        return marketDataService.getQuote(symbol).last();
    }

    /** Value of an open position: funded margin plus unrealised profit or loss. */
    public BigDecimal positionValue(PositionEntity position, BigDecimal markPrice) {
        Side side = Side.valueOf(position.getSide());
        BigDecimal funded = position.getQuantity().multiply(position.getEntryPrice());
        BigDecimal open = ExecutionModel.unrealisedPnl(side, position.getEntryPrice(), markPrice,
                position.getQuantity());
        return funded.add(open).setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
    }

    @Transactional(readOnly = true)
    public AccountSnapshot snapshot(Long userId) {
        PortfolioEntity portfolio = requirePortfolio(userId);
        List<PositionEntity> positions = openPositions(userId);
        Map<String, BigDecimal> marks = new HashMap<>();
        BigDecimal openValue = BigDecimal.ZERO;
        BigDecimal openPnl = BigDecimal.ZERO;
        BigDecimal exposure = BigDecimal.ZERO;
        for (PositionEntity position : positions) {
            BigDecimal mark = marks.computeIfAbsent(position.getSymbol(), this::markPrice);
            openValue = openValue.add(positionValue(position, mark));
            openPnl = openPnl.add(ExecutionModel.unrealisedPnl(Side.valueOf(position.getSide()),
                    position.getEntryPrice(), mark, position.getQuantity()));
            exposure = exposure.add(position.getQuantity().multiply(mark).abs());
        }
        BigDecimal equity = portfolio.getCash().add(openValue).setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
        return new AccountSnapshot(portfolio, equity, portfolio.getCash(),
                openPnl.setScale(Prices.MONEY_SCALE, Prices.ROUNDING),
                exposure.setScale(Prices.MONEY_SCALE, Prices.ROUNDING),
                positions, marks);
    }

    /** Records the current equity and keeps the peak equity used by the drawdown limit up to date. */
    @Transactional
    public PortfolioSnapshotEntity recordSnapshot(Long userId) {
        AccountSnapshot snapshot = snapshot(userId);
        PortfolioEntity portfolio = snapshot.portfolio();
        if (snapshot.equity().compareTo(portfolio.getPeakEquity()) > 0) {
            portfolio.setPeakEquity(snapshot.equity());
        }
        portfolio.setUpdatedAt(clock.instant());
        portfolioRepository.save(portfolio);

        PortfolioSnapshotEntity entity = new PortfolioSnapshotEntity();
        entity.setPortfolioId(portfolio.getId());
        entity.setTakenAt(clock.instant());
        entity.setEquity(snapshot.equity());
        entity.setCash(snapshot.cash());
        entity.setOpenPnl(snapshot.openPnl());
        return snapshotRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<PortfolioSnapshotEntity> equityCurve(Long userId) {
        return snapshotRepository.findByPortfolioIdOrderByTakenAtAsc(requirePortfolio(userId).getId());
    }

    /**
     * Point in time view of the paper account.
     *
     * @param marks last price used for each symbol, so the API can show what the valuation is based on
     */
    public record AccountSnapshot(PortfolioEntity portfolio,
                                  BigDecimal equity,
                                  BigDecimal cash,
                                  BigDecimal openPnl,
                                  BigDecimal exposure,
                                  List<PositionEntity> positions,
                                  Map<String, BigDecimal> marks) {
    }
}
