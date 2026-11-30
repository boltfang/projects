package com.bankapp.Models;

import java.time.Instant;

public record ActivityLog(String id, Long employeeId, ActionType action, Long customerId, Long accountId, Instant timestamp, String details) {}