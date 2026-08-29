package com.tradingcockpit.domain.broker;

import com.tradingcockpit.domain.model.Side;

/** Direction of an order. BUY opens a long (or closes a short) and vice versa. */
public enum OrderSide {
    BUY,
    SELL;

    public Side asPositionSide() {
        return this == BUY ? Side.LONG : Side.SHORT;
    }

    public OrderSide opposite() {
        return this == BUY ? SELL : BUY;
    }

    public static OrderSide openingSideFor(Side positionSide) {
        return positionSide == Side.LONG ? BUY : SELL;
    }
}
