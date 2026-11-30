package com.bankapp.Services;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;

public class EmployeeService {
    public static final List<String> SUGGESTED_TAGS = List.of(
            "general",
            "wire-transfer",
            "suspicious-activity",
            "customer-contact",
            "customer-request",
            "fraud-review"
        );
    private static final String SUSPICIOUS_FLAG = "suspicious-activity";
    private final NoteService noteService;

    public EmployeeService(NoteService noteService) {
        this.noteService = noteService;
    }

    public AccountNote addNote(long accountId, long employeeId, String text, List<String> tags, Long transactionId, boolean suspicious) {
        List<String> tagList = new ArrayList<>(normalizeTags(tags));
        if (suspicious && !tagList.contains(SUSPICIOUS_FLAG)) {
            tagList.add(SUSPICIOUS_FLAG);
        }
        if (tagList.isEmpty()) {
            throw new IllegalArgumentException("At least one tag must be provided.");
        }
        String formattedText = text == null ? "" : text.trim();

        AccountNote note = new AccountNote(null, accountId, employeeId, formattedText, tagList, Instant.now(), transactionId);
        return noteService.addNote(note);
    }

    public List<AccountNote> viewNotesForAccount(long accountId) {
        return noteService.viewNotesForAccount(accountId);
    }

    public List<AccountNote> filterNotes(long accountId, NoteFilter filter) {
        return noteService.filterNotes(accountId, filter);
    }

    public List<AccountNote> searchNotesByTags(List<String> tags, boolean matchAll, Long accountId) {
        List<String> tagList = normalizeTags(tags);
        if (tagList.isEmpty()) {
            throw new IllegalArgumentException("At least one tag must be provided.");
        }
        return noteService.searchNotesByTags(tagList, matchAll, accountId);
    }

    public List<Long> getAccountsWithOpenSuspiciousFlags() {
        return noteService.getAccountsWithOpenSuspiciousFlags();
    }

    public List<String> getSuggestedTags() {
        return SUGGESTED_TAGS;
    }

    public Set<String> findDistinctTags() {
        return noteService.findDistinctTags();
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        Set<String> tagSet = new HashSet<>();
        for (String tag : tags) {
            if (tag == null) { continue; }
            String normalizedTag = tag.trim()
                    .toLowerCase()
                    .replaceAll("[\\s_]+", "-")
                    .replaceAll("-{2,}", "-")
                    .replaceAll("^-|-$", "");
            if (!normalizedTag.isBlank()) {
                tagSet.add(normalizedTag);
            }
        }
        return List.copyOf(tagSet);
    }
}