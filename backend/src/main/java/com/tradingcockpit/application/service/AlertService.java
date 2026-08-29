package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.indicator.Indicators;
import com.tradingcockpit.domain.model.CandleSeries;
import com.tradingcockpit.domain.model.Quote;
import com.tradingcockpit.infrastructure.persistence.entity.AlertEntity;
import com.tradingcockpit.infrastructure.persistence.entity.NotificationEntity;
import com.tradingcockpit.infrastructure.persistence.repository.AlertRepository;
import com.tradingcockpit.infrastructure.persistence.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Set;

/**
 * Configurable alerts. Every triggered alert stores the explanation of why it fired, so a
 * notification is a learning moment rather than a trading order.
 */
@Service
public class AlertService {

    private static final Set<String> TYPES = Set.of(
            "PRICE_ABOVE", "PRICE_BELOW", "VWAP_CROSS", "MA_CROSS", "VOLUME_SPIKE", "BREAKOUT",
            "STRATEGY_SETUP", "RISK_LIMIT", "DAILY_LOSS_WARNING");

    private final AlertRepository alertRepository;
    private final NotificationRepository notificationRepository;
    private final MarketDataService marketDataService;
    private final Clock clock;

    public AlertService(AlertRepository alertRepository,
                        NotificationRepository notificationRepository,
                        MarketDataService marketDataService,
                        Clock clock) {
        this.alertRepository = alertRepository;
        this.notificationRepository = notificationRepository;
        this.marketDataService = marketDataService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AlertEntity> findAll(Long userId) {
        return alertRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public AlertEntity create(Long userId, String symbol, String type, BigDecimal level, String note) {
        if (!TYPES.contains(type)) {
            throw new BusinessRuleException("Unsupported alert type: " + type);
        }
        String canonical = marketDataService.requireInstrument(symbol).getSymbol();
        if ((type.equals("PRICE_ABOVE") || type.equals("PRICE_BELOW")) && (level == null || level.signum() <= 0)) {
            throw new BusinessRuleException("A price alert needs a price level greater than zero.");
        }
        AlertEntity alert = new AlertEntity();
        alert.setUserId(userId);
        alert.setSymbol(canonical);
        alert.setType(type);
        alert.setLevel(level);
        alert.setNote(note);
        alert.setActive(true);
        alert.setCreatedAt(clock.instant());
        return alertRepository.save(alert);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        alertRepository.delete(alertRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Alert not found")));
    }

    /**
     * Evaluates the user's active alerts against the latest data and records a notification for
     * each one that fires. Called when the client polls for notifications.
     */
    @Transactional
    public List<NotificationEntity> evaluate(Long userId) {
        for (AlertEntity alert : alertRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            if (!alert.isActive() || alert.isTriggered()) {
                continue;
            }
            String explanation = explain(alert);
            if (explanation != null) {
                alert.setTriggered(true);
                alert.setTriggeredAt(clock.instant());
                alert.setExplanation(explanation);
                alertRepository.save(alert);
                notificationRepository.save(notification(userId, alert, explanation));
            }
        }
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public List<NotificationEntity> notifications(Long userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
    }

    /** Returns the reason the alert fired, or {@code null} when the condition is not met. */
    private String explain(AlertEntity alert) {
        Quote quote = marketDataService.getQuote(alert.getSymbol());
        return switch (alert.getType()) {
            case "PRICE_ABOVE" -> quote.last().compareTo(alert.getLevel()) >= 0
                    ? "Last price " + quote.last() + " reached or crossed above " + alert.getLevel() + "."
                    : null;
            case "PRICE_BELOW" -> quote.last().compareTo(alert.getLevel()) <= 0
                    ? "Last price " + quote.last() + " reached or crossed below " + alert.getLevel() + "."
                    : null;
            case "VWAP_CROSS" -> vwapCross(alert, quote);
            case "VOLUME_SPIKE" -> volumeSpike(alert);
            default -> null;
        };
    }

    private String vwapCross(AlertEntity alert, Quote quote) {
        CandleSeries series = marketDataService.getCandles(alert.getSymbol(),
                com.tradingcockpit.domain.model.Timeframe.M5, 200);
        List<BigDecimal> vwap = Indicators.vwap(series, marketDataService.sessionZone());
        BigDecimal current = vwap.get(vwap.size() - 1);
        if (current == null) {
            return null;
        }
        BigDecimal distance = quote.last().subtract(current).abs();
        boolean close = distance.compareTo(current.multiply(BigDecimal.valueOf(0.001))) <= 0;
        return close
                ? "Price " + quote.last() + " is trading at the session VWAP (" + current + ")."
                : null;
    }

    private String volumeSpike(AlertEntity alert) {
        CandleSeries series = marketDataService.getCandles(alert.getSymbol(),
                com.tradingcockpit.domain.model.Timeframe.M5, 200);
        List<BigDecimal> relativeVolume = Indicators.relativeVolume(series, 20);
        BigDecimal current = relativeVolume.get(relativeVolume.size() - 1);
        if (current == null) {
            return null;
        }
        return current.compareTo(BigDecimal.valueOf(2)) >= 0
                ? "Volume is " + current + "x its 20 bar average. Higher volume can mean higher volatility; "
                        + "it does not indicate the direction of the move."
                : null;
    }

    private NotificationEntity notification(Long userId, AlertEntity alert, String explanation) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setTitle(alert.getType() + " - " + alert.getSymbol());
        notification.setBody(explanation + " This is an alert, not a trade recommendation.");
        notification.setSeverity("INFO");
        notification.setRead(false);
        notification.setCreatedAt(clock.instant());
        return notification;
    }
}
