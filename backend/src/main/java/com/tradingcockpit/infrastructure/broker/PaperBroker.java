package com.tradingcockpit.infrastructure.broker;

import com.tradingcockpit.application.port.Broker;
import com.tradingcockpit.application.port.MarketSubscription;
import com.tradingcockpit.application.service.AuditService;
import com.tradingcockpit.application.service.BusinessRuleException;
import com.tradingcockpit.application.service.MarketDataService;
import com.tradingcockpit.application.service.NotFoundException;
import com.tradingcockpit.application.service.PortfolioService;
import com.tradingcockpit.application.service.RiskService;
import com.tradingcockpit.application.service.StrategyCatalogService;
import com.tradingcockpit.domain.broker.ExecutionModel;
import com.tradingcockpit.domain.broker.ExecutionSettings;
import com.tradingcockpit.domain.broker.OrderRequest;
import com.tradingcockpit.domain.broker.OrderSide;
import com.tradingcockpit.domain.model.ExecutionMode;
import com.tradingcockpit.domain.model.OrderStatus;
import com.tradingcockpit.domain.model.OrderType;
import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Quote;
import com.tradingcockpit.domain.model.Side;
import com.tradingcockpit.domain.risk.RiskDecision;
import com.tradingcockpit.domain.risk.TradePlan;
import com.tradingcockpit.domain.risk.TradePlanCalculator;
import com.tradingcockpit.domain.risk.TradePlanRequest;
import com.tradingcockpit.infrastructure.persistence.entity.OrderEntity;
import com.tradingcockpit.infrastructure.persistence.entity.PortfolioEntity;
import com.tradingcockpit.infrastructure.persistence.entity.PositionEntity;
import com.tradingcockpit.infrastructure.persistence.entity.TradeEntity;
import com.tradingcockpit.infrastructure.persistence.repository.OrderRepository;
import com.tradingcockpit.infrastructure.persistence.repository.PortfolioRepository;
import com.tradingcockpit.infrastructure.persistence.repository.PositionRepository;
import com.tradingcockpit.infrastructure.persistence.repository.TradeRepository;
import com.tradingcockpit.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

/**
 * Simulated broker. Orders are never sent anywhere: they are filled against demo market data
 * with modelled slippage and fees, and every fill is clearly marked as PAPER.
 *
 * <p>Two beginner safeguards are enforced here rather than in the UI, so they cannot be
 * bypassed by calling the API directly:</p>
 * <ul>
 *   <li>An order must reference a strategy, a stop loss, a target and a written reason.</li>
 *   <li>Every order is validated by the risk engine; rejected orders are stored with their
 *       reason so the user can learn from them.</li>
 * </ul>
 */
@Service
public class PaperBroker implements Broker {

    private final OrderRepository orderRepository;
    private final PositionRepository positionRepository;
    private final TradeRepository tradeRepository;
    private final PortfolioRepository portfolioRepository;
    private final UserRepository userRepository;
    private final PortfolioService portfolioService;
    private final RiskService riskService;
    private final MarketDataService marketDataService;
    private final StrategyCatalogService strategyCatalog;
    private final TradePlanCalculator tradePlanCalculator;
    private final ExecutionSettings executionSettings;
    private final AuditService auditService;
    private final Clock clock;

    public PaperBroker(OrderRepository orderRepository,
                       PositionRepository positionRepository,
                       TradeRepository tradeRepository,
                       PortfolioRepository portfolioRepository,
                       UserRepository userRepository,
                       PortfolioService portfolioService,
                       RiskService riskService,
                       MarketDataService marketDataService,
                       StrategyCatalogService strategyCatalog,
                       TradePlanCalculator tradePlanCalculator,
                       ExecutionSettings executionSettings,
                       AuditService auditService,
                       Clock clock) {
        this.orderRepository = orderRepository;
        this.positionRepository = positionRepository;
        this.tradeRepository = tradeRepository;
        this.portfolioRepository = portfolioRepository;
        this.userRepository = userRepository;
        this.portfolioService = portfolioService;
        this.riskService = riskService;
        this.marketDataService = marketDataService;
        this.strategyCatalog = strategyCatalog;
        this.tradePlanCalculator = tradePlanCalculator;
        this.executionSettings = executionSettings;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Override
    public ExecutionMode mode() {
        return ExecutionMode.PAPER;
    }

    @Override
    @Transactional
    public OrderEntity placeOrder(Long userId, OrderRequest request) {
        requireAcknowledgedRisk(userId);
        validateRequest(request);
        marketDataService.requireInstrument(request.symbol());

        Quote quote = marketDataService.getQuote(request.symbol());
        BigDecimal reference = referencePrice(request, quote);
        Side positionSide = request.side().asPositionSide();
        PortfolioService.AccountSnapshot account = portfolioService.snapshot(userId);

        // The plan is built from the requested quantity, so the risk engine validates the risk
        // this specific order actually takes rather than a theoretical size.
        TradePlan plan = tradePlanCalculator.planForQuantity(new TradePlanRequest(
                account.equity(),
                BigDecimal.ONE,
                positionSide,
                reference,
                request.stopLoss(),
                request.takeProfit(),
                executionSettings.feePerTrade(),
                executionSettings.feePercent(),
                executionSettings.slippagePercent(),
                true), request.quantity());

        RiskDecision decision = riskService.validate(userId, plan);

        Instant now = clock.instant();
        OrderEntity order = new OrderEntity();
        order.setUserId(userId);
        order.setPortfolioId(account.portfolio().getId());
        order.setSymbol(request.symbol().toUpperCase());
        order.setSide(request.side().name());
        order.setType(request.type().name());
        order.setQuantity(request.quantity());
        order.setLimitPrice(request.limitPrice());
        order.setStopPrice(request.stopPrice());
        order.setStopLoss(request.stopLoss());
        order.setTakeProfit(request.takeProfit());
        order.setStrategyId(request.strategyId());
        order.setReason(request.reason());
        order.setPlannedRiskAmount(plan.maximumLoss());
        order.setStatus(OrderStatus.NEW.name());
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        if (!decision.approved()) {
            order.setStatus(OrderStatus.REJECTED.name());
            order.setRejectionReason(decision.rejections().stream()
                    .map(finding -> finding.code() + ": " + finding.message())
                    .reduce((a, b) -> a + " | " + b)
                    .orElse("Rejected by the risk engine"));
            orderRepository.save(order);
            auditService.record(userId, "ORDER_REJECTED", order.getSymbol(), order.getRejectionReason());
            throw new RiskRejectedException(decision, plan);
        }

        orderRepository.save(order);
        // Only market orders fill immediately in the simulator. Limit and stop orders stay
        // open until the user cancels them; they are not filled against future prices, which
        // would require look-ahead information the simulator deliberately does not use.
        if (request.type() == OrderType.MARKET) {
            fill(userId, order, reference, account.portfolio());
        }
        auditService.record(userId, "ORDER_PLACED", order.getSymbol(),
                "PAPER " + order.getSide() + " " + order.getQuantity() + " " + order.getSymbol()
                        + " strategy=" + order.getStrategyId());
        return order;
    }

    /** Fills an order and opens the corresponding position. */
    private void fill(Long userId, OrderEntity order, BigDecimal reference, PortfolioEntity portfolio) {
        OrderSide side = OrderSide.valueOf(order.getSide());
        BigDecimal fillPrice = ExecutionModel.fillPrice(side, reference, executionSettings);
        BigDecimal fee = ExecutionModel.fee(order.getQuantity(), fillPrice, executionSettings);
        BigDecimal notional = order.getQuantity().multiply(fillPrice).setScale(Prices.MONEY_SCALE, Prices.ROUNDING);
        BigDecimal required = notional.add(fee);
        if (required.compareTo(portfolio.getCash()) > 0) {
            order.setStatus(OrderStatus.REJECTED.name());
            order.setRejectionReason("INSUFFICIENT_CAPITAL: the simulated account does not have "
                    + required + " of free cash to fund this position.");
            order.setUpdatedAt(clock.instant());
            orderRepository.save(order);
            throw new BusinessRuleException(order.getRejectionReason());
        }

        Instant now = clock.instant();
        portfolio.setCash(portfolio.getCash().subtract(required));
        portfolio.setUpdatedAt(now);
        portfolioRepository.save(portfolio);

        PositionEntity position = new PositionEntity();
        position.setUserId(userId);
        position.setPortfolioId(portfolio.getId());
        position.setSymbol(order.getSymbol());
        position.setSide(side.asPositionSide().name());
        position.setQuantity(order.getQuantity());
        position.setEntryPrice(fillPrice);
        position.setStopLoss(order.getStopLoss());
        position.setTakeProfit(order.getTakeProfit());
        position.setPlannedRiskAmount(order.getPlannedRiskAmount());
        position.setEntryFee(fee);
        position.setStrategyId(order.getStrategyId());
        position.setReason(order.getReason());
        position.setStatus("OPEN");
        position.setOpenedAt(now);
        positionRepository.save(position);

        order.setStatus(OrderStatus.FILLED.name());
        order.setFilledPrice(fillPrice);
        order.setFilledAt(now);
        order.setUpdatedAt(now);
        orderRepository.save(order);
        portfolioService.recordSnapshot(userId);
    }

    @Override
    @Transactional
    public OrderEntity cancelOrder(Long userId, Long orderId) {
        OrderEntity order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new NotFoundException("Order not found"));
        if (!OrderStatus.NEW.name().equals(order.getStatus())) {
            throw new BusinessRuleException("Only open orders can be cancelled.");
        }
        order.setStatus(OrderStatus.CANCELLED.name());
        order.setUpdatedAt(clock.instant());
        auditService.record(userId, "ORDER_CANCELLED", order.getSymbol(), "Order " + orderId + " cancelled");
        return orderRepository.save(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderEntity> getOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PositionEntity> getPositions(Long userId) {
        return positionRepository.findByUserIdAndStatus(userId, "OPEN");
    }

    @Override
    @Transactional
    public PositionEntity closePosition(Long userId, Long positionId, String reason) {
        PositionEntity position = positionRepository.findByIdAndUserId(positionId, userId)
                .orElseThrow(() -> new NotFoundException("Position not found"));
        if (!"OPEN".equals(position.getStatus())) {
            throw new BusinessRuleException("This position is already closed.");
        }
        Side side = Side.valueOf(position.getSide());
        OrderSide exitSide = OrderSide.openingSideFor(side).opposite();
        BigDecimal reference = marketDataService.getQuote(position.getSymbol()).last();
        BigDecimal exitPrice = ExecutionModel.fillPrice(exitSide, reference, executionSettings);
        BigDecimal exitFee = ExecutionModel.fee(position.getQuantity(), exitPrice, executionSettings);
        BigDecimal totalFees = position.getEntryFee().add(exitFee);
        BigDecimal pnl = ExecutionModel.realisedPnl(side, position.getEntryPrice(), exitPrice,
                position.getQuantity(), totalFees);

        Instant now = clock.instant();
        PortfolioEntity portfolio = portfolioService.requirePortfolio(userId);
        // Closing returns the funded value of the position plus its profit or loss, minus the exit fee.
        BigDecimal proceeds = portfolioService.positionValue(position, exitPrice).subtract(exitFee);
        portfolio.setCash(portfolio.getCash().add(proceeds));
        portfolio.setUpdatedAt(now);
        portfolioRepository.save(portfolio);

        position.setStatus("CLOSED");
        position.setClosedAt(now);
        positionRepository.save(position);

        TradeEntity trade = new TradeEntity();
        trade.setUserId(userId);
        trade.setPortfolioId(portfolio.getId());
        trade.setPositionId(position.getId());
        trade.setSymbol(position.getSymbol());
        trade.setSide(position.getSide());
        trade.setStrategyId(position.getStrategyId());
        trade.setQuantity(position.getQuantity());
        trade.setEntryPrice(position.getEntryPrice());
        trade.setExitPrice(exitPrice);
        trade.setFees(totalFees);
        trade.setPnl(pnl);
        trade.setRMultiple(ExecutionModel.rMultiple(pnl, position.getPlannedRiskAmount()));
        trade.setPlannedRiskAmount(position.getPlannedRiskAmount());
        trade.setExitReason(reason == null || reason.isBlank() ? "MANUAL_CLOSE" : reason);
        trade.setOpenedAt(position.getOpenedAt());
        trade.setClosedAt(now);
        tradeRepository.save(trade);

        auditService.record(userId, "POSITION_CLOSED", position.getSymbol(),
                "PAPER close pnl=" + pnl + " reason=" + trade.getExitReason());
        portfolioService.recordSnapshot(userId);
        return position;
    }

    @Override
    public MarketSubscription subscribeToExecutionUpdates(Long userId, Consumer<OrderEntity> listener) {
        // The simulator fills market orders synchronously, so there is nothing to stream yet.
        // A live broker adapter would push execution reports to the listener here.
        return () -> {
        };
    }

    private void requireAcknowledgedRisk(Long userId) {
        boolean acknowledged = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"))
                .isRiskAcknowledged();
        if (!acknowledged) {
            throw new BusinessRuleException(
                    "Please read and acknowledge the trading risk warning before placing simulated orders.");
        }
    }

    private void validateRequest(OrderRequest request) {
        if (request.stopLoss() == null || request.stopLoss().signum() <= 0) {
            throw new BusinessRuleException("A stop loss is required for every order.");
        }
        if (request.takeProfit() == null || request.takeProfit().signum() <= 0) {
            throw new BusinessRuleException("A take profit target is required for every order.");
        }
        if (request.quantity() == null || request.quantity().signum() <= 0) {
            throw new BusinessRuleException("Quantity must be greater than zero.");
        }
        if (request.reason() == null || request.reason().isBlank()) {
            throw new BusinessRuleException("Write down why you are taking this trade before placing the order.");
        }
        if (request.strategyId() == null || !strategyCatalog.exists(request.strategyId())) {
            throw new BusinessRuleException("Select a known strategy before placing the order.");
        }
    }

    private BigDecimal referencePrice(OrderRequest request, Quote quote) {
        return switch (request.type()) {
            case MARKET -> quote.last();
            case LIMIT -> requirePrice(request.limitPrice(), "A limit order requires a limit price.");
            case STOP -> requirePrice(request.stopPrice(), "A stop order requires a stop price.");
        };
    }

    private BigDecimal requirePrice(BigDecimal price, String message) {
        if (price == null || price.signum() <= 0) {
            throw new BusinessRuleException(message);
        }
        return price;
    }
}
