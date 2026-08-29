package com.tradingcockpit.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Per-user display and default trading preferences. */
@Getter
@Setter
@Entity
@Table(name = "user_preferences")
public class UserPreferencesEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "time_zone", nullable = false)
    private String timeZone = "UTC";

    @Column(name = "default_timeframe", nullable = false)
    private String defaultTimeframe = "M5";

    @Column(name = "default_account_size", nullable = false)
    private BigDecimal defaultAccountSize = BigDecimal.valueOf(25000);

    @Column(name = "allow_fractional", nullable = false)
    private boolean allowFractional;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
