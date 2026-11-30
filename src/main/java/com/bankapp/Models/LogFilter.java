package com.bankapp.Models;

import java.time.LocalDateTime;

public record LogFilter(Long employeeId, ActionType action, Long accountId, LocalDateTime from, LocalDateTime to) {
    public static LogFilter none() { return new LogFilter(null, null, null, null, null); }
}