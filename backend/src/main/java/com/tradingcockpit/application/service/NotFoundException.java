package com.tradingcockpit.application.service;

/** Thrown when a resource does not exist or does not belong to the current user. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
