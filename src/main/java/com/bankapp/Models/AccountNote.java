package com.bankapp.Models;

import java.time.LocalDateTime;
import java.util.List;

public record AccountNote(String id, Long accountId, Long authorId, String text, List<String> tags, LocalDateTime createdAt, Long transactionId) {
    public AccountNote {
        tags = List.copyOf(tags);
    }
}