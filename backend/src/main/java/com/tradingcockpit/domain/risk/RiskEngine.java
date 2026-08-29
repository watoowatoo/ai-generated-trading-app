package com.tradingcockpit.domain.risk;

import com.tradingcockpit.domain.model.Prices;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Enforces the user's own risk rules before a (simulated) order is accepted.
 *
 * <p>Every rule produces an explainable {@link RiskFinding}: what triggered, why it matters and
 * what to do instead. Blocking rules make the decision {@code REJECTED}; advisory rules make it
 * {@code WARNING}. The engine is a pure function of the plan, the limits and the account state,
 * which makes it easy to unit test and impossible to bypass from the UI.</p>
 */
public class RiskEngine {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public RiskDecision validateTrade(TradePlan plan, RiskLimits limits, RiskState state) {
        List<RiskFinding> findings = new ArrayList<>();

        if (plan.stopLoss() == null || plan.stopLoss().signum() <= 0) {
            findings.add(RiskFinding.rejection("STOP_LOSS_MISSING",
                    "The trade plan has no stop loss.",
                    "Define the price at which the idea is wrong before entering."));
        }

        if (!state.sessionOpen()) {
            findings.add(RiskFinding.rejection("SESSION_CLOSED",
                    "The trading session is closed.",
                    "Day trades are opened and closed within the session. Wait for the next session."));
        }

        BigDecimal riskPercent = percentOf(plan.maximumLoss(), state.equity());
        if (riskPercent != null && riskPercent.compareTo(limits.maxRiskPerTradePercent()) > 0) {
            findings.add(RiskFinding.rejection("RISK_PER_TRADE_EXCEEDED",
                    "This trade risks " + riskPercent.setScale(2, Prices.ROUNDING) + "% of the account, the limit is "
                            + limits.maxRiskPerTradePercent() + "%.",
                    "Reduce the position size or move the stop closer to the entry."));
        }

        BigDecimal lossToday = state.realisedPnlToday().signum() < 0
                ? state.realisedPnlToday().abs() : BigDecimal.ZERO;
        BigDecimal remainingDailyBudget = limits.maxDailyLossAmount().subtract(lossToday);
        if (remainingDailyBudget.signum() <= 0) {
            findings.add(RiskFinding.rejection("DAILY_LOSS_LIMIT_EXCEEDED",
                    "The daily loss limit of " + Prices.money(limits.maxDailyLossAmount()) + " has been reached.",
                    "Stop trading for today and review the trades in the journal."));
        } else if (plan.maximumLoss().compareTo(remainingDailyBudget) > 0) {
            findings.add(RiskFinding.rejection("DAILY_LOSS_LIMIT_WOULD_BE_EXCEEDED",
                    "A full loss on this trade (" + Prices.money(plan.maximumLoss())
                            + ") would break the remaining daily loss budget of "
                            + Prices.money(remainingDailyBudget) + ".",
                    "Trade smaller or stop for the day."));
        } else if (lossToday.compareTo(limits.maxDailyLossAmount().multiply(BigDecimal.valueOf(0.5))) >= 0) {
            findings.add(RiskFinding.warning("DAILY_LOSS_WARNING",
                    "More than half of the daily loss budget is already used.",
                    "Consider reducing size or stopping for the day."));
        }

        if (state.tradesToday() >= limits.maxTradesPerDay()) {
            findings.add(RiskFinding.rejection("MAX_TRADES_REACHED",
                    "The maximum of " + limits.maxTradesPerDay() + " trades for today has been reached.",
                    "More trades rarely means more profit. Review today's trades instead."));
        } else if (limits.maxTradesPerDay() > 0
                && state.tradesToday() >= limits.maxTradesPerDay() - 1) {
            findings.add(RiskFinding.warning("OVERTRADING_RISK",
                    "This is the last trade allowed by your own daily trade limit.",
                    "Make sure this setup really matches your plan."));
        }

        if (plan.positionValue().compareTo(limits.maxPositionValue()) > 0) {
            findings.add(RiskFinding.rejection("POSITION_SIZE_TOO_LARGE",
                    "Position value " + Prices.money(plan.positionValue()) + " exceeds the configured maximum of "
                            + Prices.money(limits.maxPositionValue()) + ".",
                    "Reduce the number of units."));
        }

        BigDecimal exposureAfterTrade = state.openExposureValue().add(plan.positionValue());
        BigDecimal exposurePercent = percentOf(exposureAfterTrade, state.equity());
        if (exposurePercent != null && exposurePercent.compareTo(limits.maxPortfolioExposurePercent()) > 0) {
            findings.add(RiskFinding.rejection("PORTFOLIO_EXPOSURE_EXCEEDED",
                    "Total exposure would reach " + exposurePercent.setScale(2, Prices.ROUNDING)
                            + "% of equity, the limit is " + limits.maxPortfolioExposurePercent() + "%.",
                    "Close an existing position or trade smaller."));
        }

        if (state.consecutiveLosses() >= limits.maxConsecutiveLosses()) {
            findings.add(RiskFinding.rejection("CONSECUTIVE_LOSSES",
                    "There are " + state.consecutiveLosses() + " losing trades in a row, the limit is "
                            + limits.maxConsecutiveLosses() + ".",
                    "Take a break. Losing streaks are when revenge trading usually starts."));
        } else if (state.consecutiveLosses() >= Math.max(1, limits.maxConsecutiveLosses() - 1)) {
            findings.add(RiskFinding.warning("CONSECUTIVE_LOSSES_WARNING",
                    "You are on a streak of " + state.consecutiveLosses() + " losing trades.",
                    "Consider reducing size until you have a winning trade again."));
        }

        if (plan.riskRewardRatio().compareTo(limits.minRiskRewardRatio()) < 0) {
            findings.add(RiskFinding.rejection("RISK_REWARD_TOO_LOW",
                    "Planned risk/reward is " + plan.riskRewardRatio() + ", the minimum is "
                            + limits.minRiskRewardRatio() + ".",
                    "Find a better entry, a tighter stop or a more realistic target."));
        }

        BigDecimal drawdownPercent = drawdownPercent(state);
        if (drawdownPercent != null && drawdownPercent.compareTo(limits.maxDrawdownPercent()) >= 0) {
            findings.add(RiskFinding.rejection("MAX_DRAWDOWN_EXCEEDED",
                    "Account drawdown is " + drawdownPercent.setScale(2, Prices.ROUNDING)
                            + "%, the limit is " + limits.maxDrawdownPercent() + "%.",
                    "Stop trading and review the strategy before continuing."));
        }

        if (!plan.sufficientCapital()) {
            findings.add(RiskFinding.rejection("INSUFFICIENT_CAPITAL",
                    "The position requires " + Prices.money(plan.requiredCapital())
                            + " but the account holds " + Prices.money(state.equity()) + ".",
                    "Trade fewer units or choose a lower priced instrument."));
        }

        if (state.lastTradeAt() != null && limits.tradeCooldownMinutes() > 0) {
            Duration sinceLastTrade = Duration.between(state.lastTradeAt(), state.now());
            if (sinceLastTrade.toMinutes() < limits.tradeCooldownMinutes()) {
                findings.add(RiskFinding.warning("COOLDOWN_ACTIVE",
                        "Only " + sinceLastTrade.toMinutes() + " minute(s) since the previous trade, your cooldown is "
                                + limits.tradeCooldownMinutes() + " minutes.",
                        "Slow down: back to back trades are often impulsive."));
            }
        }

        plan.warnings().forEach(w -> findings.add(RiskFinding.warning("TRADE_PLAN_WARNING", w,
                "Review the trade plan before continuing.")));

        RiskDecisionStatus status = RiskDecisionStatus.APPROVED;
        for (RiskFinding finding : findings) {
            if (finding.severity() == RiskDecisionStatus.REJECTED) {
                status = RiskDecisionStatus.REJECTED;
                break;
            }
            status = RiskDecisionStatus.WARNING;
        }
        return new RiskDecision(status, findings);
    }

    private BigDecimal drawdownPercent(RiskState state) {
        if (state.peakEquity() == null || state.peakEquity().signum() <= 0) {
            return null;
        }
        BigDecimal drop = state.peakEquity().subtract(state.equity());
        if (drop.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return Prices.divide(drop, state.peakEquity()).multiply(HUNDRED);
    }

    private BigDecimal percentOf(BigDecimal value, BigDecimal base) {
        if (base == null || base.signum() <= 0) {
            return null;
        }
        return Prices.divide(value, base).multiply(HUNDRED);
    }
}
