package com.bankapp.Models;

import java.time.Instant;
import java.util.Set;

public record NoteFilter(Set<String> tags, boolean matchAllTags, Long authorEmployeeId, Instant from, Instant to) {
    public static NoteFilter none() { return new NoteFilter(Set.of(), false, null, null, null); }
}