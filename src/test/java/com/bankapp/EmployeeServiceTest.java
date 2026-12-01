package com.bankapp.Services;

import com.bankapp.Models.AccountNote;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import com.bankapp.Models.NoteFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {
    @Mock
    private NoteService noteService;

    @Mock
    private ActivityLogService logService;

    @InjectMocks
    private EmployeeService employeeService;

    // --- US-27, US-28, US-32, US-36: Add note, multiple tags, normalization, trimming ---

    @Test
    void addNote_normalizesTagsTrimsTextAndDelegates() {
        when(noteService.addNote(any(AccountNote.class))).thenAnswer(inv -> inv.getArgument(0));

        List<String> rawTags = Arrays.asList(
                "  Wire_Transfer  ",
                "CUSTOMER REQUEST",
                "wire-transfer",
                null,
                "  ---  ",
                "__fraud___review__"
        );

        AccountNote created = employeeService.addNote(
                1001L,
                201L,
                "   Escalated wire after callback   ",
                rawTags,
                9001L,
                false
        );

        ArgumentCaptor<AccountNote> captor = ArgumentCaptor.forClass(AccountNote.class);
        verify(noteService).addNote(captor.capture());
        AccountNote passed = captor.getValue();

        assertEquals("Escalated wire after callback", passed.text());
        assertEquals(1001L, passed.accountId());
        assertEquals(201L, passed.employeeId());
        assertEquals(9001L, passed.transactionId());
        assertNotNull(passed.createdAt());
        assertEquals(Set.of("wire-transfer", "customer-request", "fraud-review"), Set.copyOf(passed.tags()));
        assertEquals(3, passed.tags().size());
        assertEquals(passed, created);

        verify(logService).recordActivity(
                eq(201L),
                eq(ActionType.ADD_NOTE),
                isNull(),
                eq(1001L),
                any(String.class)
        );
    }

    @Test
    void addNote_noValidTagsAndNotSuspicious_throwsBeforeCallingNoteService() {
        assertThrows(IllegalArgumentException.class, () ->
                employeeService.addNote(1001L, 201L, "Text", List.of("  ", "---"), null, false)
        );
        assertThrows(IllegalArgumentException.class, () ->
                employeeService.addNote(1001L, 201L, "Text", null, null, false)
        );

        verify(noteService, never()).addNote(any());
        verify(logService, never()).recordActivity(anyLong(), any(), any(), any(), any());
    }

    @Test
    void addNote_logServiceThrowsRuntimeException_stillReturnsSavedNote() {
        Instant timestamp = Instant.parse("2026-11-30T21:00:00Z");
        AccountNote saved = new AccountNote(
                "note-99", 1001L, 201L, "Follow up note", List.of("general"), timestamp, null
        );
        when(noteService.addNote(any(AccountNote.class))).thenReturn(saved);
        doThrow(new RuntimeException("MongoDB write failed"))
                .when(logService)
                .recordActivity(anyLong(), any(), any(), any(), any());

        AccountNote result = employeeService.addNote(
                1001L, 201L, "Follow up note", List.of("general"), null, false
        );

        assertEquals(saved, result);
        verify(noteService).addNote(any(AccountNote.class));
        verify(logService).recordActivity(anyLong(), any(), any(), any(), any());
    }

    // --- US-29: Flag suspicious activity with optional transactionId ---

    @Test
    void addNote_suspiciousTrueWithNullTagsAndNullTransactionId_addsSuspiciousActivityTag() {
        when(noteService.addNote(any(AccountNote.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountNote created = employeeService.addNote(
                1001L,
                201L,
                "Unusual outbound transfer pattern",
                null,
                null,
                true
        );

        assertEquals(List.of("suspicious-activity"), created.tags());
        assertEquals(null, created.transactionId());
        verify(noteService).addNote(created);
    }

    @Test
    void addNote_suspiciousTrueWithDuplicateVariant_doesNotDuplicateSuspiciousActivityTag() {
        when(noteService.addNote(any(AccountNote.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountNote created = employeeService.addNote(
                1001L,
                201L,
                "Flagged check deposit",
                List.of("  Suspicious_Activity ", "check-deposit"),
                777L,
                true
        );

        assertEquals(2, created.tags().size());
        assertTrue(created.tags().contains("suspicious-activity"));
        assertTrue(created.tags().contains("check-deposit"));
        assertEquals(777L, created.transactionId());
    }

    // --- US-30, US-31, US-34, US-35, US-37: Read & search delegations ---

    @Test
    void viewNotesForAccount_delegatesToNoteService() {
        List<AccountNote> expected = List.of(
                new AccountNote("1", 1001L, 201L, "Note", List.of("general"), Instant.now(), null)
        );
        when(noteService.viewNotesForAccount(1001L)).thenReturn(expected);

        assertEquals(expected, employeeService.viewNotesForAccount(1001L));
        verify(noteService).viewNotesForAccount(1001L);
    }

    @Test
    void filterNotes_delegatesToNoteService() {
        NoteFilter filter = NoteFilter.none();
        List<AccountNote> expected = List.of();
        when(noteService.filterNotes(1001L, filter)).thenReturn(expected);

        assertEquals(expected, employeeService.filterNotes(1001L, filter));
        verify(noteService).filterNotes(1001L, filter);
    }

    @Test
    void searchNotesByTags_normalizesTagsAndDelegates() {
        List<AccountNote> expected = List.of();
        when(noteService.searchNotesByTags(List.of("wire-transfer", "fraud-review"), true, 1001L))
                .thenReturn(expected);

        List<AccountNote> result = employeeService.searchNotesByTags(
                Arrays.asList("  FRAUD_REVIEW ", "wire-transfer", "  "),
                true,
                1001L
        );

        assertEquals(expected, result);
        verify(noteService).searchNotesByTags(List.of("wire-transfer", "fraud-review"), true, 1001L);
    }

    @Test
    void searchNotesByTags_noValidTags_throwsWithoutCallingNoteService() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.searchNotesByTags(List.of("", " "), false, null));
        verify(noteService, never()).searchNotesByTags(any(), any(Boolean.class), any());
    }

    @Test
    void getSuggestedTagsAndFindDistinctTags_returnExpectedLists() {
        assertTrue(employeeService.getSuggestedTags().contains("suspicious-activity"));

        Set<String> expectedTags = Set.of("general", "wire-transfer");
        when(noteService.findDistinctTags()).thenReturn(expectedTags);
        assertEquals(expectedTags, employeeService.findDistinctTags());
    }

    @Test
    void getAccountsWithOpenSuspiciousFlags_delegatesToNoteService() {
        when(noteService.getAccountsWithOpenSuspiciousFlags()).thenReturn(List.of(5001L));
        assertEquals(List.of(5001L), employeeService.getAccountsWithOpenSuspiciousFlags());
    }

    // --- US-41, US-42: Activity log view & filter delegations ---

    @Test
    void viewLogsForAccount_delegatesToLogService() {
        List<ActivityLog> expected = List.of(
                new ActivityLog("log-1", 201L, ActionType.ADD_NOTE, null, 1001L, Instant.now(), "Added note")
        );
        when(logService.viewLogsForAccount(1001L)).thenReturn(expected);

        assertEquals(expected, employeeService.viewLogsForAccount(1001L));
        verify(logService).viewLogsForAccount(1001L);
    }

    @Test
    void filterLogs_delegatesToLogService() {
        LogFilter filter = LogFilter.none();
        List<ActivityLog> expected = List.of();
        when(logService.filterLogs(filter)).thenReturn(expected);

        assertEquals(expected, employeeService.filterLogs(filter));
        verify(logService).filterLogs(filter);
    }
}