package com.tradingcockpit.application.port;

/** Handle returned by streaming subscriptions; closing it stops the stream. */
public interface MarketSubscription extends AutoCloseable {

    @Override
    void close();
}
