package com.tradingcockpit.domain.risk;

import com.tradingcockpit.domain.model.Prices;
import com.tradingcockpit.domain.model.Side;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Position sizing based on risk, not on gut feeling.
 *
 * <p>The core rule is the standard risk based sizing formula:</p>
 * <pre>
 *   riskAmount  = accountBalance * maxRiskPercent / 100
 *   riskPerUnit = |effectiveEntry - effectiveStop|
 *   size        = riskAmount / riskPerUnit
 * </pre>
 *
 * <p>Two refinements make the result honest rather than optimistic:</p>
 * <ul>
 *   <li>Slippage is applied against the trader: the entry is assumed to fill slightly worse
 *       and the stop is assumed to fill slightly worse as well.</li>
 *   <li>Fees are part of the risk budget. Solving
 *       {@code size * riskPerUnit + fees(size) <= riskAmount} for {@code size} keeps the
 *       worst case loss inside the configured risk limit instead of exceeding it by the
 *       amount of the commissions.</li>
 * </ul>
 *
 * <p>Any plan that is mathematically impossible throws {@link InvalidTradePlanException}.</p>
 */
public final class TradePlanCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal HIGH_RISK_PERCENT = BigDecimal.valueOf(2);
    private static final BigDecimal MIN_RISK_REWARD = BigDecimal.valueOf(1);

    public TradePlan calculate(TradePlanRequest request) {
        List<String> errors = validate(request);
        if (!errors.isEmpty()) {
            throw new InvalidTradePlanException(errors);
        }

        Side side = request.side();
        BigDecimal slippageFactor = Prices.divide(request.slippagePercent(), HUNDRED);
        // Slippage always works against the trader: worse entry and worse stop fill.
        BigDecimal effectiveEntry = side == Side.LONG
                ? request.entryPrice().multiply(BigDecimal.ONE.add(slippageFactor))
                : request.entryPrice().multiply(BigDecimal.ONE.subtract(slippageFactor));
        BigDecimal effectiveStop = side == Side.LONG
                ? request.stopLoss().multiply(BigDecimal.ONE.subtract(slippageFactor))
                : request.stopLoss().multiply(BigDecimal.ONE.add(slippageFactor));
        BigDecimal effectiveTarget = side == Side.LONG
                ? request.takeProfit().multiply(BigDecimal.ONE.subtract(slippageFactor))
                : request.takeProfit().multiply(BigDecimal.ONE.add(slippageFactor));

        BigDecimal riskPerUnit = side == Side.LONG
                ? effectiveEntry.subtract(effectiveStop)
                : effectiveStop.subtract(effectiveEntry);
        if (riskPerUnit.signum() <= 0) {
            throw new InvalidTradePlanException(List.of(
                    "Risk per unit is zero or negative after slippage. Move the stop loss further from the entry."));
        }

        BigDecimal riskAmount = request.accountBalance()
                .multiply(request.maxRiskPercent())
                .divide(HUNDRED, Prices.SCALE, Prices.ROUNDING);

        BigDecimal feePercentFactor = Prices.divide(request.feePercent(), HUNDRED);
        BigDecimal fixedFees = request.feePerTrade().multiply(BigDecimal.valueOf(2));
        BigDecimal budget = riskAmount.subtract(fixedFees);
        if (budget.signum() <= 0) {
            throw new InvalidTradePlanException(List.of(
                    "Fixed fees consume the whole risk budget. Increase the account size or the risk per trade, "
                            + "or trade an instrument with lower fees."));
        }
        // size * riskPerUnit + size * feePercent * (entry + stop) + fixedFees <= riskAmount
        BigDecimal perUnitCost = riskPerUnit.add(feePercentFactor.multiply(effectiveEntry.add(effectiveStop)));
        BigDecimal rawSize = Prices.divide(budget, perUnitCost);
        BigDecimal positionSize = request.allowFractional()
                ? rawSize.setScale(6, RoundingMode.DOWN)
                : rawSize.setScale(0, RoundingMode.DOWN);
        if (positionSize.signum() <= 0) {
            throw new InvalidTradePlanException(List.of(
                    "The calculated position size is zero. The stop is too far away for the configured risk, "
                            + "or the account is too small for this instrument."));
        }

        return assemble(request, positionSize, rawSize, riskAmount);
    }

    /**
     * Builds the plan for a quantity the user already chose (for example when placing an order
     * with an explicit size). The risk is then an output rather than an input: the resulting
     * plan reports how much of the account the quantity actually puts at risk, which is what the
     * risk engine validates.
     */
    public TradePlan planForQuantity(TradePlanRequest request, BigDecimal quantity) {
        List<String> errors = validate(request);
        if (quantity == null || quantity.signum() <= 0) {
            errors = new ArrayList<>(errors);
            errors.add("Quantity must be greater than zero.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidTradePlanException(errors);
        }
        return assemble(request, quantity, quantity, null);
    }

    /**
     * Turns a position size into the complete set of numbers shown before a trade is taken.
     *
     * @param riskAmountBudget the configured risk budget, or {@code null} when the size was
     *                         given and the risk has to be derived from it
     */
    private TradePlan assemble(TradePlanRequest request, BigDecimal positionSize, BigDecimal rawSize,
                               BigDecimal riskAmountBudget) {
        Side side = request.side();
        BigDecimal slippageFactor = Prices.divide(request.slippagePercent(), HUNDRED);
        BigDecimal effectiveEntry = side == Side.LONG
                ? request.entryPrice().multiply(BigDecimal.ONE.add(slippageFactor))
                : request.entryPrice().multiply(BigDecimal.ONE.subtract(slippageFactor));
        BigDecimal effectiveStop = side == Side.LONG
                ? request.stopLoss().multiply(BigDecimal.ONE.subtract(slippageFactor))
                : request.stopLoss().multiply(BigDecimal.ONE.add(slippageFactor));
        BigDecimal effectiveTarget = side == Side.LONG
                ? request.takeProfit().multiply(BigDecimal.ONE.subtract(slippageFactor))
                : request.takeProfit().multiply(BigDecimal.ONE.add(slippageFactor));
        BigDecimal riskPerUnit = side == Side.LONG
                ? effectiveEntry.subtract(effectiveStop)
                : effectiveStop.subtract(effectiveEntry);
        if (riskPerUnit.signum() <= 0) {
            throw new InvalidTradePlanException(List.of(
                    "Risk per unit is zero or negative after slippage. Move the stop loss further from the entry."));
        }
        BigDecimal feePercentFactor = Prices.divide(request.feePercent(), HUNDRED);
        BigDecimal fixedFees = request.feePerTrade().multiply(BigDecimal.valueOf(2));

        BigDecimal entryNotional = positionSize.multiply(effectiveEntry);
        BigDecimal stopNotional = positionSize.multiply(effectiveStop);
        BigDecimal targetNotional = positionSize.multiply(effectiveTarget);

        BigDecimal lossFees = fixedFees.add(feePercentFactor.multiply(entryNotional.add(stopNotional)));
        BigDecimal profitFees = fixedFees.add(feePercentFactor.multiply(entryNotional.add(targetNotional)));

        BigDecimal maximumLoss = positionSize.multiply(riskPerUnit).add(lossFees);
        BigDecimal grossReward = side == Side.LONG
                ? targetNotional.subtract(entryNotional)
                : entryNotional.subtract(targetNotional);
        BigDecimal potentialProfit = grossReward.subtract(profitFees);

        BigDecimal riskAmount = riskAmountBudget != null ? riskAmountBudget : maximumLoss;
        BigDecimal riskPercent = riskAmountBudget != null
                ? request.maxRiskPercent()
                : Prices.divide(maximumLoss.multiply(HUNDRED), request.accountBalance()).setScale(4, Prices.ROUNDING);

        BigDecimal riskReward = maximumLoss.signum() > 0
                ? Prices.divide(potentialProfit, maximumLoss).setScale(2, Prices.ROUNDING)
                : BigDecimal.ZERO;

        BigDecimal slippageCost = positionSize
                .multiply(effectiveEntry.subtract(request.entryPrice()).abs())
                .add(positionSize.multiply(effectiveStop.subtract(request.stopLoss()).abs()));

        boolean sufficientCapital = entryNotional.compareTo(request.accountBalance()) <= 0;

        List<String> warnings = new ArrayList<>();
        if (riskPercent.compareTo(HIGH_RISK_PERCENT) > 0) {
            warnings.add("Risking more than 2% of the account on a single trade is aggressive for a beginner.");
        }
        if (!sufficientCapital) {
            warnings.add("The position value exceeds the account balance. Without leverage this position cannot be "
                    + "opened; with leverage the risk of a margin call increases.");
        }
        if (riskReward.compareTo(MIN_RISK_REWARD) < 0) {
            warnings.add("Risk/reward after fees and slippage is below 1.0: the target pays less than the risk.");
        }
        if (!request.allowFractional() && rawSize.subtract(positionSize).compareTo(BigDecimal.valueOf(0.5)) > 0) {
            warnings.add("Rounding down to whole units reduced the risk taken well below the configured amount.");
        }

        return new TradePlan(
                side,
                Prices.money(request.accountBalance()),
                riskPercent,
                Prices.money(request.entryPrice()),
                Prices.money(effectiveEntry),
                Prices.money(request.stopLoss()),
                Prices.money(request.takeProfit()),
                Prices.money(riskAmount),
                riskPerUnit.setScale(6, Prices.ROUNDING),
                positionSize,
                Prices.money(entryNotional),
                Prices.money(entryNotional),
                Prices.money(maximumLoss),
                Prices.money(potentialProfit),
                riskReward,
                Prices.money(lossFees.max(profitFees)),
                Prices.money(slippageCost),
                sufficientCapital,
                warnings
        );
    }

    private List<String> validate(TradePlanRequest request) {
        List<String> errors = new ArrayList<>();
        if (request.side() == null) {
            errors.add("A direction (LONG or SHORT) is required.");
        }
        if (isNotPositive(request.accountBalance())) {
            errors.add("Account balance must be greater than zero.");
        }
        if (isNotPositive(request.maxRiskPercent())) {
            errors.add("Maximum risk percentage must be greater than zero.");
        } else if (request.maxRiskPercent().compareTo(HUNDRED) > 0) {
            errors.add("Maximum risk percentage cannot exceed 100%.");
        }
        if (isNotPositive(request.entryPrice())) {
            errors.add("Entry price must be greater than zero.");
        }
        if (isNotPositive(request.stopLoss())) {
            errors.add("A stop loss greater than zero is required. Trading without a stop is not supported.");
        }
        if (isNotPositive(request.takeProfit())) {
            errors.add("Take profit must be greater than zero.");
        }
        if (request.slippagePercent().signum() < 0 || request.feePercent().signum() < 0
                || request.feePerTrade().signum() < 0) {
            errors.add("Fees and slippage cannot be negative.");
        }
        if (!errors.isEmpty()) {
            return errors;
        }
        if (request.side() == Side.LONG) {
            if (request.stopLoss().compareTo(request.entryPrice()) >= 0) {
                errors.add("For a long trade the stop loss must be below the entry price.");
            }
            if (request.takeProfit().compareTo(request.entryPrice()) <= 0) {
                errors.add("For a long trade the take profit must be above the entry price.");
            }
        } else {
            if (request.stopLoss().compareTo(request.entryPrice()) <= 0) {
                errors.add("For a short trade the stop loss must be above the entry price.");
            }
            if (request.takeProfit().compareTo(request.entryPrice()) >= 0) {
                errors.add("For a short trade the take profit must be below the entry price.");
            }
        }
        return errors;
    }

    private boolean isNotPositive(BigDecimal value) {
        return value == null || value.signum() <= 0;
    }
}
