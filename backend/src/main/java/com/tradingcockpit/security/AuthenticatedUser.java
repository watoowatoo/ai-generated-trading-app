package com.tradingcockpit.security;

/** Principal stored in the security context. */
public record AuthenticatedUser(Long id, String email, String role) {
}
