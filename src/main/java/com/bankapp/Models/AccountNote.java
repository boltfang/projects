package com.bankapp.Models;

import java.time.Instant;
import java.util.List;

public record AccountNote(String id, long accountId, long employeeId, String text, List<String> tags, Instant createdAt, Long transactionId) {
    public AccountNote {
        tags = List.copyOf(tags);
    }
}