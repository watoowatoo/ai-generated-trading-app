package com.tradingcockpit.application.service;

import com.tradingcockpit.domain.broker.ExecutionSettings;
import com.tradingcockpit.domain.risk.RiskDecision;
import com.tradingcockpit.domain.risk.TradePlan;
import com.tradingcockpit.domain.risk.TradePlanCalculator;
import com.tradingcockpit.domain.risk.TradePlanRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/** Position sizing for the trade planner, combined with a risk engine verdict. */
@Service
public class TradePlanService {

    private final TradePlanCalculator calculator;
    private final RiskService riskService;
    private final ExecutionSettings defaults;

    public TradePlanService(TradePlanCalculator calculator, RiskService riskService, ExecutionSettings defaults) {
        this.calculator = calculator;
        this.riskService = riskService;
        this.defaults = defaults;
    }

    public TradePlan calculate(TradePlanRequest request) {
        return calculator.calculate(applyDefaults(request));
    }

    /** Calculates the plan and immediately tells the user whether their own rules allow it. */
    public Result calculateAndValidate(Long userId, TradePlanRequest request) {
        TradePlan plan = calculate(request);
        RiskDecision decision = riskService.validate(userId, plan);
        return new Result(plan, decision);
    }

    public TradePlan planForQuantity(TradePlanRequest request, BigDecimal quantity) {
        return calculator.planForQuantity(applyDefaults(request), quantity);
    }

    /** Fees and slippage default to the simulator settings when the caller does not provide them. */
    private TradePlanRequest applyDefaults(TradePlanRequest request) {
        if (request.feePerTrade().signum() != 0 || request.feePercent().signum() != 0
                || request.slippagePercent().signum() != 0) {
            return request;
        }
        return new TradePlanRequest(
                request.accountBalance(),
                request.maxRiskPercent(),
                request.side(),
                request.entryPrice(),
                request.stopLoss(),
                request.takeProfit(),
                defaults.feePerTrade(),
                defaults.feePercent(),
                defaults.slippagePercent(),
                request.allowFractional());
    }

    /** A plan together with the verdict of the user's own risk rules. */
    public record Result(TradePlan plan, RiskDecision decision) {
    }
}
