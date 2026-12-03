package com.bankapp.Service;

import com.bankapp.Dao.ActivityLogDao;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Service layer for recording and querying employee audit activity logs in MongoDB.
 * Validates input identifiers, action types, and filter criteria before delegating to {ActivityLogDao}.
 */
public class ActivityLogService {
    private final ActivityLogDao activityLogDao;

    /**
     * Creates an {ActivityLogService} backed by the given DAO.
     *
     * @param activityLogDao data access object used to persist and query activity logs
     */
    public ActivityLogService(ActivityLogDao activityLogDao) {
        this.activityLogDao = activityLogDao;
    }

    /**
     * Validates and persists an employee audit log entry with the current UTC timestamp.
     * At least one of {customerId} or {accountId} must be provided.
     *
     * @param employeeId ID of the employee performing the action (must be greater than 0)
     * @param action     type of audited action performed
     * @param customerId optional target customer ID (must be greater than 0 if provided)
     * @param accountId  optional target bank account ID (must be greater than 0 if provided)
     * @param details    optional human-readable context or description for the event
     * @return the persisted {ActivityLog} entry
     * @throws IllegalArgumentException if required IDs or {action} are invalid or missing
     */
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

    /**
     * Retrieves all activity logs associated with a specific bank account.
     *
     * @param accountId target bank account ID (must be greater than 0)
     * @return matching {ActivityLog} entries for the account
     * @throws IllegalArgumentException if {accountId} is less than or equal to 0
     */
    public List<ActivityLog> viewLogsForAccount(long accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Account ID must be greater than 0");
        }
        LogFilter filter = new LogFilter(null, null, accountId, null, null);
        return activityLogDao.find(filter);
    }

    /**
     * Queries activity logs matching the criteria specified in {LogFilter}.
     *
     * @param filter filter criteria for employee ID, action type, account ID, and time bounds
     * @return list of matching {ActivityLog} entries
     */
    public List<ActivityLog> filterLogs(LogFilter filter) {
        return activityLogDao.find(filter);
    }
}