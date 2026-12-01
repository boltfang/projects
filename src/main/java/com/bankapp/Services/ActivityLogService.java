package com.bankapp.Services;

import com.bankapp.Dao.ActivityLogDao;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class ActivityLogService {
    private final ActivityLogDao activityLogDao;

    public ActivityLogService(ActivityLogDao activityLogDao) {
        this.activityLogDao = activityLogDao;
    }

    public ActivityLog recordActivity(long employeeId, ActionType action, Long customerId, Long accountId, String details) {
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Employee ID must be greater than 0");
        }
        if (action == null) {
            throw new IllegalArgumentException("Action must not be null");
        }
        if (accountId == null && customerId == null) {
            throw new IllegalArgumentException("Either Account ID or Customer ID must be provided");
        }
        if (accountId != null && accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be greater than 0");
        }
        if (customerId != null && customerId <= 0) {
            throw new IllegalArgumentException("Customer ID must be greater than 0");
        }
        String formattedDetails = details != null ? details.trim() : "";

        ActivityLog log = new ActivityLog(null, employeeId, action, customerId, accountId, Instant.now(), formattedDetails);
        return activityLogDao.insert(log);
    }

    public List<ActivityLog> viewLogsForAccount(long accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be greater than 0");
        }
        LogFilter filter = new LogFilter(null, null, accountId, null, null);
        return activityLogDao.find(filter);
    }

    public List<ActivityLog> filterLogs(LogFilter filter) {
        return activityLogDao.find(filter);
    }
}