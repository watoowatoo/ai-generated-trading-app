package com.tradingcockpit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * Environment driven configuration. No secret has a usable default: the JWT secret must be
 * provided through configuration or an environment variable.
 *
 * @param jwtSecret               HMAC secret for signing access tokens
 * @param jwtExpirationMinutes    access token lifetime
 * @param corsAllowedOrigins      origins allowed to call the API
 * @param sessionZone             exchange time zone used for sessions, VWAP and previous day levels
 * @param marketDataProvider      identifier of the market data provider to use
 * @param paperStartingCapital    starting capital of a new paper account
 * @param rateLimitRequestsPerMinute per-client request budget for the API
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String jwtSecret,
        long jwtExpirationMinutes,
        List<String> corsAllowedOrigins,
        String sessionZone,
        String marketDataProvider,
        BigDecimal paperStartingCapital,
        int rateLimitRequestsPerMinute
) {
    public AppProperties {
        jwtExpirationMinutes = jwtExpirationMinutes <= 0 ? 720 : jwtExpirationMinutes;
        corsAllowedOrigins = corsAllowedOrigins == null || corsAllowedOrigins.isEmpty()
                ? List.of("http://localhost:5173") : corsAllowedOrigins;
        sessionZone = sessionZone == null ? "America/New_York" : sessionZone;
        marketDataProvider = marketDataProvider == null ? "demo" : marketDataProvider;
        paperStartingCapital = paperStartingCapital == null ? BigDecimal.valueOf(25000) : paperStartingCapital;
        rateLimitRequestsPerMinute = rateLimitRequestsPerMinute <= 0 ? 300 : rateLimitRequestsPerMinute;
    }
}
