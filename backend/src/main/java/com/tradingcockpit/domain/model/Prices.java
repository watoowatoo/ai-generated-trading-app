package com.tradingcockpit.domain.model;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Shared rounding conventions for financial values.
 *
 * <p>All intermediate calculations use {@link #SCALE} decimals which is more than enough for
 * equity prices while keeping results deterministic (BigDecimal division requires an explicit
 * scale). Monetary results shown to the user are rounded to {@link #MONEY_SCALE}.</p>
 */
public final class Prices {

    public static final int SCALE = 8;
    public static final int MONEY_SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final MathContext MC = new MathContext(16, RoundingMode.HALF_UP);

    private Prices() {
    }

    public static BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(MONEY_SCALE, ROUNDING);
    }

    public static BigDecimal scaled(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, ROUNDING);
    }

    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor) {
        return dividend.divide(divisor, SCALE, ROUNDING);
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value);
    }

    /** Percentage change from {@code from} to {@code to}, expressed in percent (e.g. 1.25). */
    public static BigDecimal percentChange(BigDecimal from, BigDecimal to) {
        if (from == null || to == null || from.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return divide(to.subtract(from), from).multiply(BigDecimal.valueOf(100))
                .setScale(4, ROUNDING);
    }
}
