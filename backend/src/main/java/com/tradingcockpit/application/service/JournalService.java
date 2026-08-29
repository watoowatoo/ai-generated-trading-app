package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.broker.ExecutionModel;
import com.tradingcockpit.infrastructure.persistence.entity.JournalEntryEntity;
import com.tradingcockpit.infrastructure.persistence.entity.TradeEntity;
import com.tradingcockpit.infrastructure.persistence.repository.JournalEntryRepository;
import com.tradingcockpit.infrastructure.persistence.repository.TradeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Trading journal. Numbers that can be derived from the executed trade (planned risk, actual
 * risk, R multiple and P&amp;L) are filled in automatically so the user only writes down what a
 * machine cannot know: the reasoning, the emotions and the mistakes.
 */
@Service
public class JournalService {

    private final JournalEntryRepository journalRepository;
    private final TradeRepository tradeRepository;
    private final Clock clock;

    public JournalService(JournalEntryRepository journalRepository, TradeRepository tradeRepository, Clock clock) {
        this.journalRepository = journalRepository;
        this.tradeRepository = tradeRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<JournalEntryEntity> findAll(Long userId, Pageable pageable) {
        return journalRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public List<JournalEntryEntity> findAll(Long userId) {
        return journalRepository.findByUserIdOrderByTradedAtDesc(userId);
    }

    @Transactional
    public JournalEntryEntity create(Long userId, JournalEntryEntity entry) {
        entry.setId(null);
        entry.setUserId(userId);
        entry.setCreatedAt(clock.instant());
        if (entry.getTradeId() != null) {
            TradeEntity trade = tradeRepository.findById(entry.getTradeId())
                    .filter(candidate -> candidate.getUserId().equals(userId))
                    .orElseThrow(() -> new NotFoundException("Trade not found"));
            entry.setSymbol(trade.getSymbol());
            entry.setSide(trade.getSide());
            entry.setStrategyId(entry.getStrategyId() == null ? trade.getStrategyId() : entry.getStrategyId());
            entry.setPlannedRisk(trade.getPlannedRiskAmount());
            // Actual risk is what the trade really cost when it was a loss; a winning trade is
            // reported with its planned risk because the stop was never reached.
            entry.setActualRisk(trade.getPnl().signum() < 0 ? trade.getPnl().abs() : trade.getPlannedRiskAmount());
            entry.setPnl(trade.getPnl());
            entry.setRMultiple(trade.getRMultiple() != null
                    ? trade.getRMultiple()
                    : ExecutionModel.rMultiple(trade.getPnl(), trade.getPlannedRiskAmount()));
            entry.setTradedAt(trade.getClosedAt());
        }
        if (entry.getTradedAt() == null) {
            entry.setTradedAt(clock.instant());
        }
        if (entry.getSymbol() == null || entry.getSymbol().isBlank()) {
            throw new BusinessRuleException("A journal entry needs a symbol or a trade reference.");
        }
        return journalRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public JournalEntryEntity require(Long userId, Long id) {
        return journalRepository.findById(id)
                .filter(entry -> entry.getUserId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Journal entry not found"));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        journalRepository.delete(require(userId, id));
    }

    @Transactional(readOnly = true)
    public List<TradeEntity> trades(Long userId) {
        return tradeRepository.findByUserIdOrderByClosedAtDesc(userId);
    }
}
