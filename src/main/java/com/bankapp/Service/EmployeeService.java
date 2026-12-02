package com.bankapp.Service;

import DAO.EmployeeDAO;
import Models.Employee;
import com.bankapp.Models.AccountNote;
import com.bankapp.Models.ActionType;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Models.LogFilter;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Config.PasswordUtil;
import com.bankapp.Models.ActionType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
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
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    private final EmployeeDAO employeeDAO;
    private final NoteService noteService;
    private final ActivityLogService logService;

    public EmployeeService(NoteService noteService, ActivityLogService logService) {
        this(null, noteService, logService);
    }

    public EmployeeService(EmployeeDAO employeeDAO, NoteService noteService, ActivityLogService logService) {
        this.employeeDAO = employeeDAO;
        this.noteService = Objects.requireNonNull(noteService, "NoteService cannot be null");
        this.logService = Objects.requireNonNull(logService, "ActivityLogService cannot be null");
    }

    // --- Employee Authentication & Directory (Postgres / EmployeeDAO) ---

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

    public List<Employee> getAllEmployees() {
        requireEmployeeDao();
        return employeeDAO.getAllEmployees();
    }

    // --- Account Notes & Activity Logs (MongoDB) ---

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

    public List<ActivityLog> viewLogsForAccount(long accountId) {
        return logService.viewLogsForAccount(accountId);
    }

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