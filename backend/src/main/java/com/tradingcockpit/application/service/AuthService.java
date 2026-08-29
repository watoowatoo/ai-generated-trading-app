package com.tradingcockpit.application.service;

import com.tradingcockpit.config.AppProperties;
import com.tradingcockpit.domain.risk.RiskLimits;
import com.tradingcockpit.infrastructure.persistence.entity.PortfolioEntity;
import com.tradingcockpit.infrastructure.persistence.entity.RiskLimitEntity;
import com.tradingcockpit.infrastructure.persistence.entity.UserEntity;
import com.tradingcockpit.infrastructure.persistence.entity.UserPreferencesEntity;
import com.tradingcockpit.infrastructure.persistence.repository.PortfolioRepository;
import com.tradingcockpit.infrastructure.persistence.repository.RiskLimitRepository;
import com.tradingcockpit.infrastructure.persistence.repository.UserPreferencesRepository;
import com.tradingcockpit.infrastructure.persistence.repository.UserRepository;
import com.tradingcockpit.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Registration and login.
 *
 * <p>A new account is always created in PAPER mode with conservative beginner risk limits and
 * a simulated starting capital. Live trading is not available in this application.</p>
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final RiskLimitRepository riskLimitRepository;
    private final PortfolioRepository portfolioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final AuditService auditService;
    private final Clock clock;

    public AuthService(UserRepository userRepository,
                       UserPreferencesRepository preferencesRepository,
                       RiskLimitRepository riskLimitRepository,
                       PortfolioRepository portfolioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AppProperties properties,
                       AuditService auditService,
                       Clock clock) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.riskLimitRepository = riskLimitRepository;
        this.portfolioRepository = portfolioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public AuthResult register(String email, String rawPassword, String displayName) {
        String normalisedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalisedEmail)) {
            throw new BusinessRuleException("An account with this email address already exists.");
        }
        Instant now = clock.instant();
        UserEntity user = new UserEntity();
        user.setEmail(normalisedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setDisplayName(displayName.trim());
        user.setRole("USER");
        user.setRiskAcknowledged(false);
        user.setExecutionMode("PAPER");
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userRepository.save(user);

        UserPreferencesEntity preferences = new UserPreferencesEntity();
        preferences.setUserId(user.getId());
        preferences.setTimeZone(properties.sessionZone());
        preferences.setDefaultTimeframe("M5");
        preferences.setDefaultAccountSize(properties.paperStartingCapital());
        preferences.setAllowFractional(false);
        preferences.setUpdatedAt(now);
        preferencesRepository.save(preferences);

        RiskLimits defaults = RiskLimits.beginnerDefaults(properties.paperStartingCapital());
        RiskLimitEntity limits = new RiskLimitEntity();
        limits.setUserId(user.getId());
        limits.setMaxRiskPerTradePercent(defaults.maxRiskPerTradePercent());
        limits.setMaxDailyLossAmount(defaults.maxDailyLossAmount());
        limits.setMaxTradesPerDay(defaults.maxTradesPerDay());
        limits.setMaxPositionValue(defaults.maxPositionValue());
        limits.setMaxPortfolioExposurePercent(defaults.maxPortfolioExposurePercent());
        limits.setMaxConsecutiveLosses(defaults.maxConsecutiveLosses());
        limits.setMinRiskRewardRatio(defaults.minRiskRewardRatio());
        limits.setMaxDrawdownPercent(defaults.maxDrawdownPercent());
        limits.setSessionStart(defaults.sessionStart());
        limits.setSessionEnd(defaults.sessionEnd());
        limits.setTradeCooldownMinutes(defaults.tradeCooldownMinutes());
        limits.setUpdatedAt(now);
        riskLimitRepository.save(limits);

        PortfolioEntity portfolio = new PortfolioEntity();
        portfolio.setUserId(user.getId());
        portfolio.setName("Paper account");
        portfolio.setMode("PAPER");
        portfolio.setStartingCapital(properties.paperStartingCapital());
        portfolio.setCash(properties.paperStartingCapital());
        portfolio.setPeakEquity(properties.paperStartingCapital());
        portfolio.setCreatedAt(now);
        portfolio.setUpdatedAt(now);
        portfolioRepository.save(portfolio);

        auditService.record(user.getId(), "USER_REGISTERED", null, "Paper account created");
        return new AuthResult(jwtService.issueToken(user.getId(), user.getEmail(), user.getRole()), user);
    }

    @Transactional(readOnly = true)
    public AuthResult login(String email, String rawPassword) {
        UserEntity user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new BusinessRuleException("Invalid email address or password."));
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            // The same message is used for both failure modes so the API does not reveal
            // whether an email address is registered.
            throw new BusinessRuleException("Invalid email address or password.");
        }
        return new AuthResult(jwtService.issueToken(user.getId(), user.getEmail(), user.getRole()), user);
    }

    @Transactional(readOnly = true)
    public UserEntity requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public UserEntity acknowledgeRisk(Long userId) {
        UserEntity user = requireUser(userId);
        user.setRiskAcknowledged(true);
        user.setUpdatedAt(clock.instant());
        auditService.record(userId, "RISK_ACKNOWLEDGED", null, "User acknowledged the trading risk warning");
        return userRepository.save(user);
    }

    /** Result of a successful authentication. */
    public record AuthResult(String token, UserEntity user) {
    }
}
