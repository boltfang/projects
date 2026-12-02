package com.bankapp;

import DAO.BankAccountDAO;
import DAO.CustomerDAO;
import DAO.EmployeeDAO;
import DAO.TransactionDAO;
import DAO.impl.BankAccountDAOImpl;
import DAO.impl.CustomerDAOImpl;
import DAO.impl.EmployeeDAOImpl;
import DAO.impl.TransactionDAOImpl;
import Models.BankAccount;
import Models.Customer;
import Models.Employee;
import Service.BankAccountService;
import Service.CustomerService;
import Service.TransactionService;
import com.bankapp.Config.ConnectionUtil;
import com.bankapp.Config.MongoConfig;
import com.bankapp.Models.AccountNote;
import com.bankapp.Models.ActivityLog;
import com.bankapp.Service.ActivityLogService;
import com.bankapp.Service.EmployeeService;
import com.bankapp.Service.NoteService;
import com.bankapp.Models.LogFilter;
import com.bankapp.Models.NoteFilter;
import com.bankapp.Models.ActionType;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

public class Main {
    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        Properties mongoProps = MongoConfig.loadProperties("src/main/resources/application.properties");

        CustomerDAO customerDao = new CustomerDAOImpl();
        EmployeeDAO employeeDao = new EmployeeDAOImpl();
        BankAccountDAO accountDao = new BankAccountDAOImpl();
        TransactionDAO transactionDao = new TransactionDAOImpl();

        verifyPostgresConnection();

        try (MongoConfig mongoConfig = new MongoConfig(mongoProps)) {
            NoteService noteService = mongoConfig.noteService();
            ActivityLogService activityLogService = mongoConfig.activityLogService();

            CustomerService customerService = new CustomerService(customerDao);
            BankAccountService accountService = new BankAccountService(accountDao);
            TransactionService transactionService = new TransactionService(transactionDao, accountDao);
            EmployeeService employeeService = new EmployeeService(employeeDao, noteService, activityLogService);

            runApp(customerService, accountService, transactionService, employeeService, noteService, activityLogService);
        }
    }

    private static void verifyPostgresConnection() {
        try (Connection conn = ConnectionUtil.getConnection()) {
            if (conn == null || conn.isClosed()) {
                throw new IllegalStateException("PostgreSQL connection could not be opened.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to connect to PostgreSQL.", e);
        }
    }

    private static void runApp(
            CustomerService customerService,
            BankAccountService accountService,
            TransactionService transactionService,
            EmployeeService employeeService,
            NoteService noteService,
            ActivityLogService activityLogService
    ) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            printMainMenu();
            System.out.print("Select an option: ");
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> registerCustomerMenu(scanner, customerService);
                    case "2" -> customerSessionMenu(scanner, customerService, accountService, transactionService);
                    case "3" -> registerEmployeeMenu(scanner, employeeService);
                    case "4" -> employeeSessionMenu(
                            scanner,
                            customerService,
                            accountService,
                            transactionService,
                            employeeService,
                            noteService,
                            activityLogService
                    );
                    case "0" -> {
                        running = false;
                        System.out.println("Exiting BankApp CLI.");
                    }
                    default -> System.out.println("Invalid selection. Please try again.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }

            System.out.println();
        }
    }

    private static void printMainMenu() {
        System.out.println("==== BankApp CLI ====");
        System.out.println("1. Register Customer");
        System.out.println("2. Customer Login");
        System.out.println("3. Register Employee");
        System.out.println("4. Employee Login");
        System.out.println("0. Exit");
    }

    // --- Customer Flows ---

    private static void registerCustomerMenu(Scanner scanner, CustomerService customerService) {
        System.out.print("First name: ");
        String firstName = scanner.nextLine().trim();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine().trim();

        System.out.print("Email: ");
        String email = scanner.nextLine().trim();

        System.out.print("Password (min 8 chars): ");
        String password = scanner.nextLine();

        System.out.print("Address: ");
        String address = scanner.nextLine().trim();

        Customer customer = new Customer(0, firstName, lastName, email, password, address);
        customerService.registerCustomer(customer);
        System.out.println("Customer registered successfully.");
    }

    private static void customerSessionMenu(
            Scanner scanner,
            CustomerService customerService,
            BankAccountService accountService,
            TransactionService transactionService
    ) {
        System.out.print("Customer email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();
        Customer loggedIn = customerService.loginCustomer(email, password);
        int customerId = loggedIn.getCustomerId();
        System.out.println("Welcome, " + loggedIn.getFirstName() + " " + loggedIn.getLastName()
                + " (ID: " + customerId + ")");

        boolean inSession = true;
        while (inSession) {
            System.out.println("\n--- Customer Menu ---");
            System.out.println("1. Open Account (CHECKING / SAVINGS)");
            System.out.println("2. View My Accounts");
            System.out.println("3. Close Account");
            System.out.println("4. Deposit");
            System.out.println("5. Withdraw");
            System.out.println("6. Transfer");
            System.out.println("7. View Transaction History");
            System.out.println("8. Filter Transactions by Type");
            System.out.println("9. Update Profile");
            System.out.println("0. Logout");
            System.out.print("Choose: ");
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> {
                        System.out.print("Account type (CHECKING / SAVINGS): ");
                        String type = scanner.nextLine().trim().toUpperCase();
                        System.out.print("Account number: ");
                        String acctNum = scanner.nextLine().trim();
                        double initialDeposit = readDouble(scanner, "Initial deposit (>= 0): ");

                        BankAccount account = new BankAccount(0, customerId, acctNum, type, initialDeposit, "ACTIVE");
                        accountService.createAccount(account);
                        System.out.println("Account created.");
                    }
                    case "2" -> {
                        List<BankAccount> accounts = accountService.getAccountsByCustomerId(customerId);
                        if (accounts.isEmpty()) {
                            System.out.println("No accounts found.");
                        } else {
                            for (BankAccount a : accounts) {
                                System.out.printf(" - ID: %d | #%s | %s | Balance: %.2f | Status: %s%n",
                                        a.getAccountId(), a.getAccountNumber(), a.getAccountType(), a.getBalance(), a.getStatus());
                            }
                        }
                    }
                    case "3" -> {
                        int accountId = readInt(scanner, "Account ID to close: ");
                        requireOwnedAccount(accountService, customerId, accountId);
                        accountService.closeAccount(accountId);
                        System.out.println("Account closed.");
                    }
                    case "4" -> {
                        int accountId = readInt(scanner, "Account ID: ");
                        requireOwnedAccount(accountService, customerId, accountId);
                        double amount = readDouble(scanner, "Deposit amount: ");
                        transactionService.deposit(accountId, amount, null);
                        System.out.println("Deposit completed.");
                    }
                    case "5" -> {
                        int accountId = readInt(scanner, "Account ID: ");
                        requireOwnedAccount(accountService, customerId, accountId);
                        double amount = readDouble(scanner, "Withdrawal amount: ");
                        transactionService.withdraw(accountId, amount, null);
                        System.out.println("Withdrawal completed.");
                    }
                    case "6" -> {
                        int fromId = readInt(scanner, "From Account ID: ");
                        requireOwnedAccount(accountService, customerId, fromId);
                        int toId = readInt(scanner, "To Account ID: ");
                        double amount = readDouble(scanner, "Transfer amount: ");
                        transactionService.transfer(fromId, toId, amount, null);
                        System.out.println("Transfer completed.");
                    }
                    case "7" -> {
                        int accountId = readInt(scanner, "Account ID: ");
                        requireOwnedAccount(accountService, customerId, accountId);
                        var txList = transactionService.getTransactionsByAccountId(accountId);
                        if (txList.isEmpty()) {
                            System.out.println("No transactions found.");
                        } else {
                            txList.forEach(tx -> System.out.printf(" - #%d | %s | %.2f | Resulting Balance: %.2f | %s%n",
                                    tx.getTransactionId(), tx.getTransactionType(), tx.getAmount(), tx.getResult(),
                                    formatDateTime(tx.getDate())));
                        }
                    }
                    case "8" -> {
                        int accountId = readInt(scanner, "Account ID: ");
                        requireOwnedAccount(accountService, customerId, accountId);
                        System.out.print("Transaction type (e.g. DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT): ");
                        String txType = scanner.nextLine().trim();
                        var txList = transactionService.getTransactionsByType(accountId, txType);
                        if (txList.isEmpty()) {
                            System.out.println("No matching transactions found.");
                        } else {
                            txList.forEach(tx -> System.out.printf(" - #%d | %s | %.2f | Resulting Balance: %.2f | %s%n",
                                    tx.getTransactionId(), tx.getTransactionType(), tx.getAmount(), tx.getResult(),
                                    formatDateTime(tx.getDate())));
                        }
                    }
                    case "9" -> {
                        System.out.print("New first name (blank to keep current): ");
                        String fn = scanner.nextLine().trim();
                        System.out.print("New last name (blank to keep current): ");
                        String ln = scanner.nextLine().trim();
                        System.out.print("New address (blank to keep current): ");
                        String addr = scanner.nextLine().trim();

                        if (!fn.isEmpty()) loggedIn.setFirstName(fn);
                        if (!ln.isEmpty()) loggedIn.setLastName(ln);
                        if (!addr.isEmpty()) loggedIn.setAddress(addr);

                        customerService.updateCustomer(loggedIn);
                        System.out.println("Profile updated.");
                    }
                    case "0" -> inSession = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Action failed: " + e.getMessage());
            }
        }
    }

    // --- Employee Flows ---

    private static void registerEmployeeMenu(Scanner scanner, EmployeeService employeeService) {
        System.out.print("First name: ");
        String firstName = scanner.nextLine().trim();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine().trim();

        System.out.print("Email: ");
        String email = scanner.nextLine().trim();

        System.out.print("Password (min 8 chars): ");
        String password = scanner.nextLine();

        Employee employee = new Employee(0, firstName, lastName, email, password);
        employeeService.registerEmployee(employee);
        System.out.println("Employee registered successfully.");
    }

    private static void employeeSessionMenu(
            Scanner scanner,
            CustomerService customerService,
            BankAccountService accountService,
            TransactionService transactionService,
            EmployeeService employeeService,
            NoteService noteService,
            ActivityLogService activityLogService
    ) {
        System.out.print("Employee email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();

        Employee loggedIn = employeeService.loginEmployee(email, password);
        requireEmployeeRole(loggedIn);
        long employeeId = loggedIn.getEmployeeId();
        System.out.println("Logged in as " + loggedIn.getFirstName() + " " + loggedIn.getLastName()
                + " (ID: " + employeeId + ")");

        boolean inSession = true;
        while (inSession) {
            System.out.println("\n--- Employee Menu ---");
            System.out.println("1. List All Customers");
            System.out.println("2. View Customer Accounts & Transactions");
            System.out.println("3. Freeze Account");
            System.out.println("4. Unfreeze Account");
            System.out.println("5. Perform Wire Transfer (with Note)");
            System.out.println("6. Add Account Note (with Tags)");
            System.out.println("7. View Notes for Account");
            System.out.println("8. Filter Notes by Tags, Author, Date Range");
            System.out.println("9. View Accounts with Open Suspicious Flags");
            System.out.println("10. View Activity Logs for Account");
            System.out.println("11. Filter Activity Logs");
            System.out.println("0. Logout");
            System.out.print("Choose: ");
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> {
                        List<Customer> customers = customerService.getAllCustomers();
                        customers.forEach(c -> System.out.printf(" - ID: %d | %s %s | %s%n",
                                c.getCustomerId(), c.getFirstName(), c.getLastName(), c.getEmail()));
                    }
                    case "2" -> {
                        int targetCustomerId = readInt(scanner, "Customer ID: ");
                        Customer c = customerService.getCustomerById(targetCustomerId);
                        System.out.println("Customer: " + c.getFirstName() + " " + c.getLastName() + " (" + c.getEmail() + ")");
                        List<BankAccount> accounts = accountService.getAccountsByCustomerId(targetCustomerId);
                        for (BankAccount a : accounts) {
                            System.out.printf("  Account #%d (%s) | Balance: %.2f | Status: %s%n",
                                    a.getAccountId(), a.getAccountType(), a.getBalance(), a.getStatus());
                            transactionService.getTransactionsByAccountId(a.getAccountId())
                                    .forEach(tx -> System.out.printf("    - Tx #%d: %s %.2f (Result: %.2f) on %s%n",
                                            tx.getTransactionId(), tx.getTransactionType(), tx.getAmount(), tx.getResult(),
                                            formatDateTime(tx.getDate())));
                        }

                        try {
                            activityLogService.recordActivity(
                                    employeeId,
                                    ActionType.VIEW_ACCOUNT,
                                    (long) targetCustomerId,
                                    null,
                                    "Viewed accounts and transactions for customer #" + targetCustomerId
                            );
                        } catch (RuntimeException logEx) {
                            System.out.println("Warning: failed to record activity log: " + logEx.getMessage());
                        }
                    }
                    case "3" -> {
                        long accountId = readLong(scanner, "Account ID to freeze: ");
                        accountService.freezeAccount((int) accountId);
                        System.out.print("Reason / note for freeze: ");
                        String reason = scanner.nextLine().trim();
                        employeeService.addNote(
                                accountId,
                                employeeId,
                                reason,
                                List.of("account-frozen"),
                                null,
                                false,
                                ActionType.FREEZE_ACCOUNT
                        );
                        System.out.println("Account frozen and note recorded.");
                    }
                    case "4" -> {
                        long accountId = readLong(scanner, "Account ID to unfreeze: ");
                        accountService.unfreezeAccount((int) accountId);
                        System.out.print("Review outcome / note for unfreeze: ");
                        String reason = scanner.nextLine().trim();
                        employeeService.addNote(
                                accountId,
                                employeeId,
                                reason,
                                List.of("account-unfrozen"),
                                null,
                                false,
                                ActionType.UNFREEZE_ACCOUNT
                        );
                        System.out.println("Account unfrozen and note recorded.");
                    }
                    case "5" -> {
                        int fromId = readInt(scanner, "From Account ID: ");
                        int toId = readInt(scanner, "To Account ID: ");
                        double amount = readDouble(scanner, "Wire transfer amount: ");
                        System.out.print("Required note explaining wire transfer: ");
                        String noteText = scanner.nextLine().trim();
                        if (noteText.isEmpty()) {
                            throw new IllegalArgumentException("A note is required for wire transfers.");
                        }

                        transactionService.transfer(fromId, toId, amount, (int) employeeId);
                        try {
                            employeeService.addNote(
                                    fromId,
                                    employeeId,
                                    "Wire transfer of " + amount + " to account #" + toId + ": " + noteText,
                                    List.of("wire-transfer", "customer-request"),
                                    null,
                                    false,
                                    ActionType.WIRE_TRANSFER
                            );
                        } catch (RuntimeException noteEx) {
                            System.out.println("Wire transfer succeeded in PostgreSQL, but note failed: " + noteEx.getMessage());
                        }
                        System.out.println("Wire transfer completed.");
                    }
                    case "6" -> {
                        long accountId = readLong(scanner, "Account ID: ");
                        System.out.println("Suggested tags: " + String.join(", ", employeeService.getSuggestedTags()));
                        System.out.println("Existing tags: " + String.join(", ", employeeService.findDistinctTags()));
                        System.out.print("Tags (comma-separated): ");
                        List<String> tags = Arrays.asList(scanner.nextLine().split(","));
                        System.out.print("Note text: ");
                        String text = scanner.nextLine().trim();
                        System.out.print("Flag as suspicious activity? (y/n): ");
                        boolean suspicious = scanner.nextLine().trim().equalsIgnoreCase("y");

                        boolean hasSuspiciousTag = tags.stream()
                                .map(t -> t.trim().toLowerCase().replaceAll("[\\s_]+", "-"))
                                .anyMatch("suspicious-activity"::equals);

                        Long transactionId = null;
                        if (suspicious || hasSuspiciousTag) {
                            System.out.print("Link a transaction ID? (enter ID or press Enter to skip): ");
                            String txInput = scanner.nextLine().trim();
                            if (!txInput.isEmpty()) {
                                long parsedTxId = Long.parseLong(txInput);
                                if (parsedTxId <= 0) {
                                    throw new IllegalArgumentException("Transaction ID must be positive.");
                                }
                                transactionId = parsedTxId;
                            }
                        }

                        AccountNote saved = employeeService.addNote(accountId, employeeId, text, tags, transactionId, suspicious, ActionType.ADD_NOTE);
                        System.out.println("Note saved with tags: " + saved.tags()
                                + (saved.transactionId() != null ? " | Linked Tx #" + saved.transactionId() : ""));
                    }
                    case "7" -> {
                        long accountId = readLong(scanner, "Account ID: ");
                        List<AccountNote> notes = employeeService.viewNotesForAccount(accountId);
                        if (notes.isEmpty()) {
                            System.out.println("No notes found for account " + accountId);
                        } else {
                            for (AccountNote n : notes) {
                                System.out.printf(" - [%s] Tags: %s | By Emp #%d | %s%n",
                                        formatDateTime(n.createdAt()), n.tags(), n.employeeId(), n.text());
                            }
                        }
                    }
                    case "8" -> {
                        long accountId = readLong(scanner, "Account ID: ");

                        System.out.print("Tags (comma-separated, blank for none): ");
                        String tagInput = scanner.nextLine().trim();
                        Set<String> tags = new HashSet<>();
                        if (!tagInput.isEmpty()) {
                            for (String tag : tagInput.split(",")) {
                                if (!tag.isBlank()) {
                                    tags.add(tag.trim());
                                }
                            }
                        }

                        boolean matchAllTags = false;
                        if (tags.size() > 1) {
                            System.out.print("Match ALL tags? (y/n): ");
                            matchAllTags = scanner.nextLine().trim().equalsIgnoreCase("y");
                        }

                        System.out.print("Author / Employee ID (blank for any): ");
                        String empInput = scanner.nextLine().trim();
                        Long filterEmployeeId = empInput.isEmpty() ? null : Long.parseLong(empInput);

                        System.out.print("From date (yyyy-MM-dd, blank for none): ");
                        String fromInput = scanner.nextLine().trim();
                        Instant from = fromInput.isEmpty()
                                ? null
                                : LocalDate.parse(fromInput).atStartOfDay(ZoneId.systemDefault()).toInstant();

                        System.out.print("To date (yyyy-MM-dd, blank for none): ");
                        String toInput = scanner.nextLine().trim();
                        Instant to = toInput.isEmpty()
                                ? null
                                : LocalDate.parse(toInput).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusNanos(1);

                        NoteFilter filter = new NoteFilter(tags, matchAllTags, filterEmployeeId, from, to);
                        List<AccountNote> matches = noteService.filterNotes(accountId, filter);

                        if (matches.isEmpty()) {
                            System.out.println("No matching notes found.");
                        } else {
                            for (AccountNote n : matches) {
                                System.out.printf(" - [%s] Tags: %s | Emp #%d | %s%n",
                                        formatDateTime(n.createdAt()), n.tags(), n.employeeId(), n.text());
                            }
                        }
                    }
                    case "9" -> {
                        List<Long> flaggedAccounts = employeeService.getAccountsWithOpenSuspiciousFlags();
                        if (flaggedAccounts.isEmpty()) {
                            System.out.println("No accounts with open suspicious-activity flags.");
                        } else {
                            System.out.println("Accounts with open suspicious flags: " + flaggedAccounts);
                        }
                    }
                    case "10" -> {
                        long accountId = readLong(scanner, "Account ID: ");
                        List<ActivityLog> logs = employeeService.viewLogsForAccount(accountId);
                        if (logs.isEmpty()) {
                            System.out.println("No activity logs found for account " + accountId);
                        } else {
                            logs.forEach(log -> System.out.printf(" - [%s] Emp #%d | %s | %s%n",
                                    formatDateTime(log.timestamp()), log.employeeId(), log.action(), log.details()));
                        }
                    }
                    case "11" -> {
                        System.out.print("Employee ID (blank for any): ");
                        String empInput = scanner.nextLine().trim();
                        Long filterEmployeeId = empInput.isEmpty() ? null : Long.parseLong(empInput);

                        System.out.print("Action type (e.g. FREEZE_ACCOUNT, UNFREEZE_ACCOUNT, WIRE_TRANSFER, ADD_NOTE, or blank for any): ");
                        String actionInput = scanner.nextLine().trim();
                        ActionType action = null;
                        if (!actionInput.isEmpty()) {
                            String normalizedAction = actionInput
                                    .trim()
                                    .toUpperCase()
                                    .replaceAll("[\\s-]+", "_");
                            action = ActionType.valueOf(normalizedAction);
                        }

                        System.out.print("Account ID (blank for any): ");
                        String acctInput = scanner.nextLine().trim();
                        Long accountId = acctInput.isEmpty() ? null : Long.parseLong(acctInput);

                        System.out.print("From date (yyyy-MM-dd, blank for none): ");
                        String fromInput = scanner.nextLine().trim();
                        Instant from = fromInput.isEmpty()
                                ? null
                                : LocalDate.parse(fromInput).atStartOfDay(ZoneId.systemDefault()).toInstant();

                        System.out.print("To date (yyyy-MM-dd, blank for none): ");
                        String toInput = scanner.nextLine().trim();
                        Instant to = toInput.isEmpty()
                                ? null
                                : LocalDate.parse(toInput).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusNanos(1);

                        LogFilter filter = new LogFilter(filterEmployeeId, action, accountId, from, to);
                        List<ActivityLog> logs = activityLogService.filterLogs(filter);

                        if (logs.isEmpty()) {
                            System.out.println("No matching activity logs found.");
                        } else {
                            for (ActivityLog log : logs) {
                                System.out.printf(" - [%s] Emp #%d | %s | Acct: %s | Cust: %s | %s%n",
                                        formatDateTime(log.timestamp()),
                                        log.employeeId(),
                                        log.action(),
                                        log.accountId() != null ? "#" + log.accountId() : "N/A",
                                        log.customerId() != null ? "#" + log.customerId() : "N/A",
                                        log.details());
                            }
                        }
                    }
                    case "0" -> inSession = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }
    }

    private static BankAccount requireOwnedAccount(BankAccountService accountService, int customerId, int accountId) {
        BankAccount account = accountService.getAccountById(accountId);
        if (account == null) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
        if (account.getCustomerId() != customerId) {
            throw new SecurityException("Unauthorized: you can only access your own accounts.");
        }
        return account;
    }

    private static void requireEmployeeRole(Employee employee) {
        if (employee == null || employee.getRole() == null || !employee.getRole().equalsIgnoreCase("EMPLOYEE")) {
            throw new SecurityException("Unauthorized: only users with the EMPLOYEE role can access the employee menu.");
        }
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "N/A" : dateTime.format(DISPLAY_FORMATTER);
    }

    private static String formatDateTime(Instant instant) {
        return instant == null
                ? "N/A"
                : instant.atZone(ZoneId.systemDefault()).toLocalDateTime().format(DISPLAY_FORMATTER);
    }

    private static int readInt(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return Integer.parseInt(scanner.nextLine().trim());
    }

    private static long readLong(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return Long.parseLong(scanner.nextLine().trim());
    }

    private static double readDouble(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return Double.parseDouble(scanner.nextLine().trim());
    }
}