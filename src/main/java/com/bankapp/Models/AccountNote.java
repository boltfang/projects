package com.bankapp.Models;

import java.time.Instant;
import java.util.List;

public record AccountNote(String id, Long accountId, Long authorId, String text, List<String> tags, Instant createdAt, Long transactionId) {
    public AccountNote {
        tags = List.copyOf(tags);
    }
}