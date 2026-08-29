package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.strategy.TradingStrategy;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registry of the available (educational) strategies. */
@Service
public class StrategyCatalogService {

    private final Map<String, TradingStrategy> strategies = new LinkedHashMap<>();

    public StrategyCatalogService(List<TradingStrategy> tradingStrategies) {
        tradingStrategies.forEach(strategy -> strategies.put(strategy.getId(), strategy));
    }

    public List<TradingStrategy> findAll() {
        return List.copyOf(strategies.values());
    }

    public TradingStrategy require(String id) {
        TradingStrategy strategy = strategies.get(id);
        if (strategy == null) {
            throw new NotFoundException("Unknown strategy: " + id);
        }
        return strategy;
    }

    public boolean exists(String id) {
        return strategies.containsKey(id);
    }
}
