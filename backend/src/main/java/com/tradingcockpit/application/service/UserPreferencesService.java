package com.tradingcockpit.application.service;

import com.tradingcockpit.infrastructure.persistence.entity.UserPreferencesEntity;
import com.tradingcockpit.infrastructure.persistence.repository.UserPreferencesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;

/** User preferences (time zone, default timeframe, default account size). */
@Service
public class UserPreferencesService {

    private final UserPreferencesRepository repository;
    private final Clock clock;

    public UserPreferencesService(UserPreferencesRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserPreferencesEntity require(Long userId) {
        return repository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("No preferences for this user"));
    }

    @Transactional
    public UserPreferencesEntity update(Long userId, String timeZone, String defaultTimeframe,
                                        BigDecimal defaultAccountSize, boolean allowFractional) {
        UserPreferencesEntity preferences = require(userId);
        preferences.setTimeZone(timeZone);
        preferences.setDefaultTimeframe(defaultTimeframe);
        preferences.setDefaultAccountSize(defaultAccountSize);
        preferences.setAllowFractional(allowFractional);
        preferences.setUpdatedAt(clock.instant());
        return repository.save(preferences);
    }
}
