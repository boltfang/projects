package com.bankapp.Service;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Dao.NoteDao;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Service layer for validating and querying employee account notes and suspicious-flag
 * indicators backed by {NoteDao}.
 */
public class NoteService {
    private final NoteDao noteDao;

    /**
     * Creates a {NoteService} backed by the given DAO.
     *
     * @param noteDao data access object used to persist and query account notes
     */
    public NoteService(NoteDao noteDao) {
        this.noteDao = noteDao;
    }

    /**
     * Validates and inserts a new account note (US-27).
     *
     * @param note account note to persist
     * @return the saved {AccountNote}
     * @throws IllegalArgumentException if {note} is null, IDs are not positive, or text is blank
     */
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

    /**
     * Retrieves all notes on an account ordered newest first (US-30).
     *
     * @param accountId target bank account ID (must be greater than 0)
     * @return list of {AccountNote} entries for the account
     * @throws IllegalArgumentException if {accountId} is less than or equal to 0
     */
    public List<AccountNote> viewNotesForAccount(long accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be provided and greater than 0");
        }
        return noteDao.findByAccount(accountId, NoteFilter.none());
    }

    /**
     * Filters notes on an account by tag, author employee ID, or date range (US-31).
     *
     * @param accountId target bank account ID (must be greater than 0)
     * @param filter    optional filter criteria; defaults to {NoteFilter#none()} when null
     * @return matching {AccountNote} entries for the account
     * @throws IllegalArgumentException if {accountId} is invalid, {filter.employeeId()} is not positive,
     *                                  or {filter.from()} is after {filter.to()}
     */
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

    /**
     * Searches notes by one or more tags on a single account or across all accounts (US-34).
     *
     * @param tags      list of tags to search for (must contain at least one non-blank tag)
     * @param matchAll  {true} to match all provided tags; {false} to match any tag
     * @param accountId optional account ID to restrict results to a single account, or {null} for all accounts
     * @return matching {AccountNote} entries
     * @throws IllegalArgumentException if {accountId} is not positive or no non-blank tags are provided
     */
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

    /**
     * Retrieves bank account IDs that currently have open suspicious-activity flags.
     *
     * @return list of account IDs with open suspicious flags
     */
    public List<Long> getAccountsWithOpenSuspiciousFlags() {
        return noteDao.findAccountsWithOpenSuspiciousFlags();
    }

    /**
     * Retrieves all distinct tags recorded across stored notes.
     *
     * @return set of distinct tag names
     */
    public Set<String> findDistinctTags() {
        return noteDao.findDistinctTags();
    }
}