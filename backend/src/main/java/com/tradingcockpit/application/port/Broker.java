package com.tradingcockpit.application.port;

import com.tradingcockpit.domain.broker.OrderRequest;
import com.tradingcockpit.domain.model.ExecutionMode;
import com.tradingcockpit.infrastructure.persistence.entity.OrderEntity;
import com.tradingcockpit.infrastructure.persistence.entity.PositionEntity;

import java.util.List;
import java.util.function.Consumer;

/**
 * Execution port. Only a paper (simulated) implementation exists today; a real broker adapter
 * can be added later without touching the strategy, risk or journal domain.
 *
 * <p>Implementations must never execute an order that the risk engine rejected.</p>
 */
public interface Broker {

    /** PAPER for the simulator. A live implementation would report LIVE. */
    ExecutionMode mode();

    OrderEntity placeOrder(Long userId, OrderRequest request);

    OrderEntity cancelOrder(Long userId, Long orderId);

    List<OrderEntity> getOrders(Long userId);

    List<PositionEntity> getPositions(Long userId);

    /** Flattens an open position at the current market price. */
    PositionEntity closePosition(Long userId, Long positionId, String reason);

    MarketSubscription subscribeToExecutionUpdates(Long userId, Consumer<OrderEntity> listener);
}
