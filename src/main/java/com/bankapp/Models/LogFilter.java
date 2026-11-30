package com.bankapp.Models;

import java.time.Instant;

public record LogFilter(Long employeeId, ActionType action, Long accountId, Instant from, Instant to) {
    public static LogFilter none() { return new LogFilter(null, null, null, null, null); }
}