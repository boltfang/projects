package com.bankapp.Services;

import com.bankapp.Dao.ActivityLogDao;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityLogServiceTest {

    @Mock
    private ActivityLogDao activityLogDao;

    @InjectMocks
    private ActivityLogService activityLogService;

    @Test
    void recordActivity_validInput_trimsDetailsAndInsertsLog() {
        Instant now = Instant.now();
        ActivityLog expected = new ActivityLog(
                "abc123", 10L, ActionType.WIRE_TRANSFER, 20L, 30L, now, "Sent $500 wire"
        );
        when(activityLogDao.insert(any(ActivityLog.class))).thenReturn(expected);

        ActivityLog result = activityLogService.recordActivity(
                10L, ActionType.WIRE_TRANSFER, 20L, 30L, "  Sent $500 wire  "
        );

        assertEquals(expected, result);

        ArgumentCaptor<ActivityLog> captor = ArgumentCaptor.forClass(ActivityLog.class);
        verify(activityLogDao).insert(captor.capture());
        ActivityLog inserted = captor.getValue();

        assertEquals(10L, inserted.employeeId());
        assertEquals(ActionType.WIRE_TRANSFER, inserted.action());
        assertEquals(20L, inserted.customerId());
        assertEquals(30L, inserted.accountId());
        assertEquals("Sent $500 wire", inserted.details());
        assertNotNull(inserted.timestamp());
    }

    @Test
    void recordActivity_nullDetails_defaultsToEmptyString() {
        when(activityLogDao.insert(any(ActivityLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ActivityLog result = activityLogService.recordActivity(
                10L, ActionType.VIEW_ACCOUNT, 20L, null, null
        );

        assertEquals("", result.details());
        assertEquals(20L, result.customerId());
        assertEquals(null, result.accountId());
    }

    @Test
    void recordActivity_onlyCustomerIdOrOnlyAccountId_succeeds() {
        when(activityLogDao.insert(any(ActivityLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ActivityLog byCustomer = activityLogService.recordActivity(
                10L, ActionType.VIEW_ACCOUNT, 20L, null, "Viewed profile"
        );
        ActivityLog byAccount = activityLogService.recordActivity(
                10L, ActionType.FREEZE_ACCOUNT, null, 30L, "Froze account"
        );

        assertEquals(20L, byCustomer.customerId());
        assertEquals(30L, byAccount.accountId());
    }

    @Test
    void recordActivity_invalidInputs_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(0L, ActionType.WIRE_TRANSFER, 20L, 30L, "test"));
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(-1L, ActionType.WIRE_TRANSFER, 20L, 30L, "test"));
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(10L, null, 20L, 30L, "test"));
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(10L, ActionType.WIRE_TRANSFER, null, null, "test"));
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(10L, ActionType.WIRE_TRANSFER, 20L, 0L, "test"));
        assertThrows(IllegalArgumentException.class,
                () -> activityLogService.recordActivity(10L, ActionType.WIRE_TRANSFER, -3L, 30L, "test"));

        verify(activityLogDao, never()).insert(any());
    }

    @Test
    void viewLogsForAccount_validAccountId_queriesWithAccountFilter() {
        LogFilter expectedFilter = new LogFilter(null, null, 30L, null, null);
        List<ActivityLog> logs = List.of(
                new ActivityLog("1", 10L, ActionType.ADD_NOTE, 20L, 30L, Instant.now(), "Note added")
        );
        when(activityLogDao.find(expectedFilter)).thenReturn(logs);

        List<ActivityLog> result = activityLogService.viewLogsForAccount(30L);

        assertEquals(logs, result);
        verify(activityLogDao).find(expectedFilter);
    }

    @Test
    void viewLogsForAccount_nonPositiveAccountId_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> activityLogService.viewLogsForAccount(0L));
        assertThrows(IllegalArgumentException.class, () -> activityLogService.viewLogsForAccount(-10L));
        verify(activityLogDao, never()).find(any());
    }

    @Test
    void filterLogs_delegatesFilterToDao() {
        LogFilter filter = new LogFilter(
                10L,
                ActionType.UNFREEZE_ACCOUNT,
                30L,
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-30T23:59:59Z")
        );
        List<ActivityLog> logs = List.of();
        when(activityLogDao.find(filter)).thenReturn(logs);

        List<ActivityLog> result = activityLogService.filterLogs(filter);

        assertEquals(logs, result);
        verify(activityLogDao).find(filter);
    }

    @Test
    void filterLogs_nullFilter_delegatesNullToDao() {
        when(activityLogDao.find(null)).thenReturn(List.of());

        List<ActivityLog> result = activityLogService.filterLogs(null);

        assertEquals(List.of(), result);
        verify(activityLogDao).find(null);
    }
}