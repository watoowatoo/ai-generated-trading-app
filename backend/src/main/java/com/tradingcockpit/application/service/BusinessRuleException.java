package com.tradingcockpit.application.service;

import java.util.List;

/** Thrown when a request is well formed but breaks a business rule. */
public class BusinessRuleException extends RuntimeException {

    private final List<String> details;

    public BusinessRuleException(String message) {
        this(message, List.of());
    }

    public BusinessRuleException(String message, List<String> details) {
        super(message);
        this.details = List.copyOf(details);
    }

    public List<String> getDetails() {
        return details;
    }
}
