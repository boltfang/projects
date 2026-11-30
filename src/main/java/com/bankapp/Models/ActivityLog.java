package com.bankapp.Models;

import java.time.LocalDateTime;

public record ActivityLog(String id, Long employeeId, ActionType action, Long customerId, Long accountId, LocalDateTime timestamp, String details) {}