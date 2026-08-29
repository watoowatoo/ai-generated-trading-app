package com.tradingcockpit.application.service;

import com.tradingcockpit.infrastructure.persistence.entity.WatchlistEntity;
import com.tradingcockpit.infrastructure.persistence.entity.WatchlistItemEntity;
import com.tradingcockpit.infrastructure.persistence.repository.WatchlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/** Watchlist management. Symbols must exist in the instrument universe. */
@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final MarketDataService marketDataService;
    private final Clock clock;

    public WatchlistService(WatchlistRepository watchlistRepository, MarketDataService marketDataService, Clock clock) {
        this.watchlistRepository = watchlistRepository;
        this.marketDataService = marketDataService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<WatchlistEntity> findAll(Long userId) {
        return watchlistRepository.findByUserIdOrderByIdAsc(userId);
    }

    @Transactional(readOnly = true)
    public WatchlistEntity require(Long userId, Long id) {
        return watchlistRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Watchlist not found"));
    }

    @Transactional
    public WatchlistEntity create(Long userId, String name, List<String> symbols) {
        WatchlistEntity watchlist = new WatchlistEntity();
        watchlist.setUserId(userId);
        watchlist.setName(name.trim());
        watchlist.setCreatedAt(clock.instant());
        if (symbols != null) {
            symbols.forEach(symbol -> watchlist.getItems().add(newItem(watchlist, symbol)));
        }
        return watchlistRepository.save(watchlist);
    }

    @Transactional
    public WatchlistEntity addSymbol(Long userId, Long watchlistId, String symbol) {
        WatchlistEntity watchlist = require(userId, watchlistId);
        boolean alreadyPresent = watchlist.getItems().stream()
                .anyMatch(item -> item.getSymbol().equalsIgnoreCase(symbol));
        if (!alreadyPresent) {
            watchlist.getItems().add(newItem(watchlist, symbol));
        }
        return watchlistRepository.save(watchlist);
    }

    @Transactional
    public WatchlistEntity removeSymbol(Long userId, Long watchlistId, String symbol) {
        WatchlistEntity watchlist = require(userId, watchlistId);
        watchlist.getItems().removeIf(item -> item.getSymbol().equalsIgnoreCase(symbol));
        return watchlistRepository.save(watchlist);
    }

    @Transactional
    public void delete(Long userId, Long watchlistId) {
        watchlistRepository.delete(require(userId, watchlistId));
    }

    private WatchlistItemEntity newItem(WatchlistEntity watchlist, String symbol) {
        String canonical = marketDataService.requireInstrument(symbol).getSymbol();
        WatchlistItemEntity item = new WatchlistItemEntity();
        item.setWatchlist(watchlist);
        item.setSymbol(canonical);
        item.setCreatedAt(clock.instant());
        return item;
    }
}
