package com.bankapp.Services;

import com.bankapp.Dao.NoteDao;
import com.bankapp.Models.AccountNote;
import com.bankapp.Models.NoteFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {
    @Mock
    private NoteDao noteDao;

    @InjectMocks
    private NoteService noteService;

    private AccountNote sampleNote() {
        return new AccountNote(
                "note-1",
                1001L,
                201L,
                "Customer requested wire transfer review",
                List.of("wire-transfer", "customer-request"),
                Instant.parse("2026-11-30T10:00:00Z"),
                9001L
        );
    }

    // --- US-27: Add note & validation edge cases ---

    @Test
    void addNote_validNote_insertsAndReturnsNote() {
        AccountNote note = sampleNote();
        when(noteDao.insert(note)).thenReturn(note);

        AccountNote saved = noteService.addNote(note);

        assertEquals(note, saved);
        verify(noteDao).insert(note);
    }

    @Test
    void addNote_nullTransactionId_insertsAndReturnsNote() {
        AccountNote note = new AccountNote(
                null, 1001L, 201L, "General check-in", List.of("general"), Instant.now(), null
        );
        when(noteDao.insert(note)).thenReturn(note);

        AccountNote saved = noteService.addNote(note);

        assertEquals(note, saved);
        verify(noteDao).insert(note);
    }

    @Test
    void addNote_nullNote_throwsAndDoesNotInsert() {
        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(null));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_zeroAccountId_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, 0L, 201L, "Note text", List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_negativeAccountId_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, -10L, 201L, "Note text", List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_zeroEmployeeId_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, 1001L, 0L, "Note text", List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_negativeEmployeeId_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, 1001L, -5L, "Note text", List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_nullText_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, 1001L, 201L, null, List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    @Test
    void addNote_blankText_throwsAndDoesNotInsert() {
        AccountNote invalid = new AccountNote(
                null, 1001L, 201L, "   ", List.of("general"), Instant.now(), null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.addNote(invalid));
        verify(noteDao, never()).insert(any());
    }

    // --- US-30: View notes for account ---

    @Test
    void viewNotesForAccount_validId_delegatesWithNoFilter() {
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByAccount(1001L, NoteFilter.none())).thenReturn(expected);

        List<AccountNote> result = noteService.viewNotesForAccount(1001L);

        assertEquals(expected, result);
        verify(noteDao).findByAccount(1001L, NoteFilter.none());
    }

    @Test
    void viewNotesForAccount_nonPositiveId_throws() {
        assertThrows(IllegalArgumentException.class, () -> noteService.viewNotesForAccount(0L));
        assertThrows(IllegalArgumentException.class, () -> noteService.viewNotesForAccount(-1L));
        verify(noteDao, never()).findByAccount(any(Long.class), any());
    }

    // --- US-31: Filter notes ---

    @Test
    void filterNotes_nonPositiveAccountId_throws() {
        assertThrows(IllegalArgumentException.class, () -> noteService.filterNotes(0L, NoteFilter.none()));
        verify(noteDao, never()).findByAccount(any(Long.class), any());
    }

    @Test
    void filterNotes_nullFilter_usesNoneFilter() {
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByAccount(1001L, NoteFilter.none())).thenReturn(expected);

        List<AccountNote> result = noteService.filterNotes(1001L, null);

        assertEquals(expected, result);
        verify(noteDao).findByAccount(1001L, NoteFilter.none());
    }

    @Test
    void filterNotes_nonPositiveEmployeeIdInFilter_throws() {
        NoteFilter invalidEmployee = new NoteFilter(
                Set.of("general"), false, 0L, null, null
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.filterNotes(1001L, invalidEmployee));
        verify(noteDao, never()).findByAccount(any(Long.class), any());
    }

    @Test
    void filterNotes_fromAfterTo_throws() {
        NoteFilter invalidRange = new NoteFilter(
                Set.of("fraud-review"),
                false,
                201L,
                Instant.parse("2026-11-30T12:00:00Z"),
                Instant.parse("2026-11-30T11:00:00Z")
        );

        assertThrows(IllegalArgumentException.class, () -> noteService.filterNotes(1001L, invalidRange));
        verify(noteDao, never()).findByAccount(any(Long.class), any());
    }

    @Test
    void filterNotes_fromEqualTo_succeeds() {
        Instant sameTime = Instant.parse("2026-11-30T12:00:00Z");
        NoteFilter equalBounds = new NoteFilter(Set.of("general"), false, null, sameTime, sameTime);
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByAccount(1001L, equalBounds)).thenReturn(expected);

        List<AccountNote> result = noteService.filterNotes(1001L, equalBounds);

        assertEquals(expected, result);
        verify(noteDao).findByAccount(1001L, equalBounds);
    }

    @Test
    void filterNotes_validFilter_delegatesToDao() {
        NoteFilter filter = new NoteFilter(
                Set.of("suspicious-activity"),
                true,
                201L,
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-30T23:59:59Z")
        );
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByAccount(1001L, filter)).thenReturn(expected);

        List<AccountNote> result = noteService.filterNotes(1001L, filter);

        assertEquals(expected, result);
        verify(noteDao).findByAccount(1001L, filter);
    }

    // --- US-34: Search notes by tags ---

    @Test
    void searchNotesByTags_nonPositiveAccountId_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> noteService.searchNotesByTags(List.of("general"), false, 0L));
        verify(noteDao, never()).findByTags(any(), any(Boolean.class), any());
    }

    @Test
    void searchNotesByTags_nullOrEmptyTagList_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> noteService.searchNotesByTags(null, false, null));
        assertThrows(IllegalArgumentException.class,
                () -> noteService.searchNotesByTags(Collections.emptyList(), false, null));
        verify(noteDao, never()).findByTags(any(), any(Boolean.class), any());
    }

    @Test
    void searchNotesByTags_filtersBlankAndNullTagsAndDelegatesAcrossAllAccounts() {
        List<String> inputTags = Arrays.asList("fraud-review", null, "  ", "wire-transfer");
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByTags(eq(Set.of("fraud-review", "wire-transfer")), eq(true), eq(null)))
                .thenReturn(expected);

        List<AccountNote> result = noteService.searchNotesByTags(inputTags, true, null);

        assertEquals(expected, result);
        verify(noteDao).findByTags(Set.of("fraud-review", "wire-transfer"), true, null);
    }

    @Test
    void searchNotesByTags_singleAccountId_delegatesWithAccountId() {
        List<AccountNote> expected = List.of(sampleNote());
        when(noteDao.findByTags(Set.of("fraud-review"), false, 1001L)).thenReturn(expected);

        List<AccountNote> result = noteService.searchNotesByTags(List.of("fraud-review"), false, 1001L);

        assertEquals(expected, result);
        verify(noteDao).findByTags(Set.of("fraud-review"), false, 1001L);
    }

    @Test
    void searchNotesByTags_onlyBlankTags_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> noteService.searchNotesByTags(List.of("", "   "), false, 1001L));
        verify(noteDao, never()).findByTags(any(), any(Boolean.class), any());
    }

    // --- US-35 & US-37: Distinct tags & open suspicious flags ---

    @Test
    void findDistinctTags_returnsDaoResult() {
        Set<String> tags = Set.of("customer-contact", "fraud-review", "wire-transfer");
        when(noteDao.findDistinctTags()).thenReturn(tags);

        Set<String> result = noteService.findDistinctTags();

        assertEquals(tags, result);
        verify(noteDao).findDistinctTags();
    }

    @Test
    void getAccountsWithOpenSuspiciousFlags_returnsDaoResult() {
        List<Long> openAccounts = List.of(1001L, 1042L);
        when(noteDao.findAccountsWithOpenSuspiciousFlags()).thenReturn(openAccounts);

        List<Long> result = noteService.getAccountsWithOpenSuspiciousFlags();

        assertEquals(openAccounts, result);
        verify(noteDao).findAccountsWithOpenSuspiciousFlags();
    }
}