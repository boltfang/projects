package com.bankapp.Service;

import DAO.EmployeeDAO;
import Models.Employee;
import com.bankapp.Models.AccountNote;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Config.PasswordUtil;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Coordinates employee authentication and directory operations in PostgreSQL with
 * account notes and audit activity logging in MongoDB.
 */
public class EmployeeService {
    /** Default recommended tags for classifying account notes. */
    public static final List<String> SUGGESTED_TAGS = List.of(
            "general",
            "wire-transfer",
            "suspicious-activity",
            "customer-contact",
            "customer-request",
            "fraud-review"
    );
    private static final String SUSPICIOUS_FLAG = "suspicious-activity";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    private final EmployeeDAO employeeDAO;
    private final NoteService noteService;
    private final ActivityLogService logService;

    /**
     * Creates an {EmployeeService} without an {EmployeeDAO} for note and log operations.
     *
     * @param noteService  service handling account notes in MongoDB
     * @param logService   service handling employee audit activity logs in MongoDB
     * @throws NullPointerException if {noteService} or {logService} is null
     */
    public EmployeeService(NoteService noteService, ActivityLogService logService) {
        this(null, noteService, logService);
    }

    /**
     * Creates an {EmployeeService} with full PostgreSQL directory and MongoDB note/log support.
     *
     * @param employeeDAO  optional DAO for PostgreSQL employee persistence
     * @param noteService  service handling account notes in MongoDB
     * @param logService   service handling employee audit activity logs in MongoDB
     * @throws NullPointerException if {noteService} or {logService} is null
     */
    public EmployeeService(EmployeeDAO employeeDAO, NoteService noteService, ActivityLogService logService) {
        this.employeeDAO = employeeDAO;
        this.noteService = Objects.requireNonNull(noteService, "NoteService cannot be null");
        this.logService = Objects.requireNonNull(logService, "ActivityLogService cannot be null");
    }

    // --- Employee Authentication & Directory (Postgres / EmployeeDAO) ---

    /**
     * Validates employee registration details, hashes the password via {PasswordUtil},
     * and persists the new employee record.
     *
     * @param employee employee entity to register
     * @throws IllegalStateException    if {employeeDAO} is not configured
     * @throws IllegalArgumentException if {employee} is null or any required field is invalid
     */
    public void registerEmployee(Employee employee) {
        requireEmployeeDao();
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }
        if (employee.getFirstName() == null || employee.getFirstName().trim().isEmpty()) {
            throw new IllegalArgumentException("First name is required");
        }
        if (employee.getLastName() == null || employee.getLastName().trim().isEmpty()) {
            throw new IllegalArgumentException("Last name is required");
        }
        if (employee.getEmail() == null || !employee.getEmail().matches(EMAIL_REGEX)) {
            throw new IllegalArgumentException("Invalid email address");
        }
        if (employee.getPassword() == null || employee.getPassword().length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        }
        employee.setPassword(PasswordUtil.hashPassword(employee.getPassword()));
        employeeDAO.registerEmployee(employee);
    }

    /**
     * Authenticates an employee by email and password, verifying PBKDF2 hash credentials
     * and enforcing the {EMPLOYEE} role.
     *
     * @param email    employee email address (trimmed before lookup)
     * @param password plaintext password to verify
     * @return authenticated {Employee} record
     * @throws IllegalStateException    if {employeeDAO} is not configured
     * @throws IllegalArgumentException if email/password are missing or credentials are invalid
     * @throws SecurityException        if the account does not have the {EMPLOYEE} role
     */
    public Employee loginEmployee(String email, String password) {
        requireEmployeeDao();
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }

        Employee employee = employeeDAO.loginEmployee(email.trim());
        if (employee == null || !PasswordUtil.verifyPassword(password, employee.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        if (employee.getRole() == null || !employee.getRole().equalsIgnoreCase("EMPLOYEE")) {
            throw new SecurityException("Access denied: employee role required.");
        }
        return employee;
    }

    /**
     * Retrieves an employee record by ID.
     *
     * @param employeeId employee identifier (must be greater than 0)
     * @return matching {Employee}
     * @throws IllegalStateException    if {employeeDAO} is not configured
     * @throws IllegalArgumentException if {employeeId} is invalid or no employee is found
     */
    public Employee getEmployeeById(int employeeId) {
        requireEmployeeDao();
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee ID");
        }

        Employee employee = employeeDAO.getEmployeeById(employeeId);
        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        return employee;
    }

    /**
     * Retrieves all employee records from the directory.
     *
     * @return list of all {Employee} records
     * @throws IllegalStateException if {employeeDAO} is not configured
     */
    public List<Employee> getAllEmployees() {
        requireEmployeeDao();
        return employeeDAO.getAllEmployees();
    }

    // --- Account Notes & Activity Logs (MongoDB) ---

    /**
     * Adds a note to an account using {ActionType#ADD_NOTE} for audit logging.
     *
     * @param accountId     target bank account ID
     * @param employeeId    author employee ID
     * @param text          note body text
     * @param tags          raw tags to normalize and attach (must yield at least one tag)
     * @param transactionId optional related transaction ID
     * @param suspicious    whether to flag the note with {suspicious-activity}
     * @return the saved {AccountNote}
     * @throws IllegalArgumentException if no valid tags remain after normalization
     */
    public AccountNote addNote(
            long accountId,
            long employeeId,
            String text,
            List<String> tags,
            Long transactionId,
            boolean suspicious
    ) {
        return addNote(accountId, employeeId, text, tags, transactionId, suspicious, ActionType.ADD_NOTE);
    }

    /**
     * Normalizes tags, saves an {AccountNote} in MongoDB, and records an audit log entry.
     *
     * @param accountId     target bank account ID
     * @param employeeId    author employee ID
     * @param text          note body text
     * @param tags          raw tags to normalize and attach (must yield at least one tag)
     * @param transactionId optional related transaction ID
     * @param suspicious    whether to ensure {suspicious-activity} is included in tags
     * @param action        audited {ActionType} to record (defaults to {ActionType#ADD_NOTE} if null)
     * @return the saved {AccountNote}
     * @throws IllegalArgumentException if no valid tags remain after normalization
     */
    public AccountNote addNote(
            long accountId,
            long employeeId,
            String text,
            List<String> tags,
            Long transactionId,
            boolean suspicious,
            ActionType action
    ) {
        List<String> tagList = new ArrayList<>(normalizeTags(tags));
        if (suspicious && !tagList.contains(SUSPICIOUS_FLAG)) {
            tagList.add(SUSPICIOUS_FLAG);
        }
        if (tagList.isEmpty()) {
            throw new IllegalArgumentException("At least one tag must be provided.");
        }
        String formattedText = text == null ? "" : text.trim();

        AccountNote note = new AccountNote(
                null,
                accountId,
                employeeId,
                formattedText,
                tagList,
                Instant.now(),
                transactionId
        );
        AccountNote savedNote = noteService.addNote(note);

        ActionType logAction = action != null ? action : ActionType.ADD_NOTE;
        recordActivityLog(
                employeeId,
                logAction,
                null,
                accountId,
                "Added note with tags: " + String.join(", ", tagList)
        );
        return savedNote;
    }

    /**
     * Retrieves all notes for a given bank account.
     *
     * @param accountId target bank account ID
     * @return list of {AccountNote} entries for the account
     */
    public List<AccountNote> viewNotesForAccount(long accountId) {
        return noteService.viewNotesForAccount(accountId);
    }

    /**
     * Filters notes for a specific account using a {NoteFilter}.
     *
     * @param accountId target bank account ID
     * @param filter    filtering criteria for tags, author, and date bounds
     * @return matching {AccountNote} entries
     */
    public List<AccountNote> filterNotes(long accountId, NoteFilter filter) {
        return noteService.filterNotes(accountId, filter);
    }

    /**
     * Normalizes input tags and searches notes on a single account or across all accounts.
     *
     * @param tags      raw tag strings to normalize and match
     * @param matchAll  {true} to require all normalized tags; {false} for any match
     * @param accountId optional bank account ID to scope the search, or {null} for all accounts
     * @return matching {AccountNote} entries
     * @throws IllegalArgumentException if no valid tags remain after normalization
     */
    public List<AccountNote> searchNotesByTags(List<String> tags, boolean matchAll, Long accountId) {
        List<String> tagList = normalizeTags(tags);
        if (tagList.isEmpty()) {
            throw new IllegalArgumentException("At least one tag must be provided.");
        }
        return noteService.searchNotesByTags(tagList, matchAll, accountId);
    }

    /**
     * Returns account IDs that currently have open suspicious-activity flags.
     *
     * @return list of account IDs with open suspicious flags
     */
    public List<Long> getAccountsWithOpenSuspiciousFlags() {
        return noteService.getAccountsWithOpenSuspiciousFlags();
    }

    /**
     * Returns the predefined list of suggested note tags.
     *
     * @return list of suggested tag names
     */
    public List<String> getSuggestedTags() {
        return SUGGESTED_TAGS;
    }

    /**
     * Returns all distinct normalized tags present across stored notes.
     *
     * @return set of distinct tag names
     */
    public Set<String> findDistinctTags() {
        return noteService.findDistinctTags();
    }

    /**
     * Retrieves audit activity logs associated with a bank account.
     *
     * @param accountId target bank account ID
     * @return list of {ActivityLog} entries for the account
     */
    public List<ActivityLog> viewLogsForAccount(long accountId) {
        return logService.viewLogsForAccount(accountId);
    }

    /**
     * Filters audit activity logs using a {LogFilter}.
     *
     * @param filter filtering criteria for employee, action, account, and date bounds
     * @return matching {ActivityLog} entries
     */
    public List<ActivityLog> filterLogs(LogFilter filter) {
        return logService.filterLogs(filter);
    }

    private void requireEmployeeDao() {
        if (employeeDAO == null) {
            throw new IllegalStateException("EmployeeDAO is not configured on EmployeeService.");
        }
    }

    private void recordActivityLog(
            long employeeId,
            ActionType action,
            Long customerId,
            Long accountId,
            String details
    ) {
        try {
            logService.recordActivity(employeeId, action, customerId, accountId, details);
        } catch (RuntimeException e) {
            System.err.println("Failed to record activity log (" + action + "): " + e.getMessage());
        }
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }

        Set<String> tagSet = new HashSet<>();
        for (String tag : tags) {
            if (tag == null) {
                continue;
            }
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