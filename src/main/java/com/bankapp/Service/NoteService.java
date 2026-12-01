package com.bankapp.Services;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Dao.NoteDao;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoteService {
    private final NoteDao noteDao;

    public NoteService(NoteDao noteDao) {
        this.noteDao = noteDao;
    }

    // US-27: As a bank employee, I want to add a text note to an account so that other employees know about relevant interactions or concerns.
    public AccountNote addNote(AccountNote note) {
        if (note == null) {
            throw new IllegalArgumentException("Note must be provided");
        }
        if (note.accountId() <= 0) {
            throw new IllegalArgumentException("Account ID must be provided and greater than 0");
        }
        if (note.employeeId() <= 0) {
            throw new IllegalArgumentException("Employee ID must be provided and greater than 0");
        }
        if (note.text() == null || note.text().isBlank()) {
            throw new IllegalArgumentException("Note text must be provided and not empty");
        }

        return noteDao.insert(note);
    }
    
    // US-30: As a bank employee, I want to view all notes on an account, newest first, so that I understand its history before taking action
    public List<AccountNote> viewNotesForAccount(long accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be provided and greater than 0");
        }
        return noteDao.findByAccount(accountId, NoteFilter.none());
    }

    // US-31: As a bank employee, I want to filter notes by tag, author, or date range so that I can find specific notes quickly.
    public List<AccountNote> filterNotes(long accountId, NoteFilter filter) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be provided and greater than 0");
        }
        if (filter == null) {
            return noteDao.findByAccount(accountId, NoteFilter.none());
        }
        if (filter.employeeId() != null && filter.employeeId() <= 0) {
            throw new IllegalArgumentException("Employee ID must be provided and greater than 0");
        }
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new IllegalArgumentException("From date must be before or equal to To date");
        }

        return noteDao.findByAccount(accountId, filter);
    }

    // US-34: As a bank employee, I want to search notes by one or more tags, on a single account or across all accounts, so that I can find related notes (e.g., every note tagged fraud-review).
    public List<AccountNote> searchNotesByTags(List<String> tags, boolean matchAll, Long accountId) {
        if (accountId != null && accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be greater than 0");
        }
        if (tags == null || tags.isEmpty()) {
            throw new IllegalArgumentException("At least one tag is required to search");
        }

        Set<String> tagSet = new HashSet<>();
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                tagSet.add(tag);
            }
        }
        if (tagSet.isEmpty()) {
            throw new IllegalArgumentException("At least one tag is required to search");
        }
        return noteDao.findByTags(tagSet, matchAll, accountId);
    }

    public List<Long> getAccountsWithOpenSuspiciousFlags() {
        return noteDao.findAccountsWithOpenSuspiciousFlags();
    }

    public Set<String> findDistinctTags() {
        return noteDao.findDistinctTags();
    }
}