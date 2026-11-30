package com.bankapp.Models;

import java.time.LocalDateTime;
import java.util.Set;

public record NoteFilter(Set<String> tags, boolean matchAllTags, Long authorEmployeeId, LocalDateTime from, LocalDateTime to) {
    public static NoteFilter none() { return new NoteFilter(Set.of(), false, null, null, null); }
}