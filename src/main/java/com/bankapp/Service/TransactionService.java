package Service;

import DAO.TransactionDAO;
import DAO.BankAccountDAO;
import Models.Transaction;
import Models.BankAccount;
import java.util.List;
import java.time.LocalDateTime;

/**
 * Service layer for executing deposits, withdrawals, transfers, and ledger lookups/filtering
 * backed by {TransactionDAO} and {BankAccountDAO}.
 */
public class TransactionService {

    private TransactionDAO transactionDAO;
    private BankAccountDAO bankAccountDAO;

    /**
     * Creates a {TransactionService} with the required transaction and account DAOs.
     *
     * @param transactionDAO data access object for persisting and querying transactions
     * @param bankAccountDAO data access object for bank account operations
     */
    public TransactionService(TransactionDAO transactionDAO, BankAccountDAO bankAccountDAO) {
        this.transactionDAO = transactionDAO;
        this.bankAccountDAO = bankAccountDAO;
    }

    /**
     * Deposits a positive finite amount into a bank account, optionally attributed to an employee.
     *
     * @param accountId  target bank account ID (must be greater than 0)
     * @param amount     positive finite deposit amount
     * @param employeeId optional ID of the employee initiating the deposit
     * @throws IllegalArgumentException if {accountId} is not positive or {amount} is non-positive or non-finite
     */
    public void deposit(int accountId, double amount, Integer employeeId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        transactionDAO.deposit(accountId, amount, employeeId);
    }

    /**
     * Withdraws a positive finite amount from a bank account, optionally attributed to an employee.
     *
     * @param accountId  target bank account ID (must be greater than 0)
     * @param amount     positive finite withdrawal amount
     * @param employeeId optional ID of the employee initiating the withdrawal
     * @throws IllegalArgumentException if {accountId} is not positive or {amount} is non-positive or non-finite
     */
    public void withdraw(int accountId, double amount, Integer employeeId) {

        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        transactionDAO.withdraw(accountId, amount, employeeId);
    }

    /**
     * Transfers a positive finite amount between two distinct bank accounts, optionally attributed to an employee.
     *
     * @param fromAccountId source bank account ID (must be greater than 0 and differ from {toAccountId})
     * @param toAccountId   destination bank account ID (must be greater than 0)
     * @param amount        positive finite transfer amount
     * @param employeeId    optional ID of the employee initiating the transfer
     * @throws IllegalArgumentException if either account ID is invalid, both IDs are equal, or {amount} is non-positive or non-finite
     */
    public void transfer(int fromAccountId, int toAccountId,
                         double amount, Integer employeeId) {

        if (fromAccountId <= 0 || toAccountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (fromAccountId == toAccountId) {
            throw new IllegalArgumentException(
                    "Cannot transfer to the same account"
            );
        }
        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }
        transactionDAO.transfer(
                fromAccountId, toAccountId, amount, employeeId
        );
    }

    /**
     * Validates and records a {Transaction} entry.
     *
     * @param transaction transaction entity to persist
     * @throws IllegalArgumentException if {transaction} is null, has a non-positive or infinite amount,
     *                                  or is missing a transaction type
     */
    public void addTransaction(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null");
        }
        if (transaction.getAmount() <= 0 || Double.isInfinite(transaction.getAmount())) {
            throw new IllegalArgumentException(
                    "Transaction amount must be greater than zero"
            );
        }
        if (transaction.getTransactionType() == null ||
                transaction.getTransactionType().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Transaction type is required"
            );
        }
        transactionDAO.addTransaction(transaction);
    }

    /**
     * Retrieves a single transaction by its ID.
     *
     * @param transactionId transaction identifier (must be greater than 0)
     * @return matching {Transaction}
     * @throws IllegalArgumentException if {transactionId} is invalid or no transaction is found
     */
    public Transaction getTransactionById(int transactionId) {
        if (transactionId <= 0) {
            throw new IllegalArgumentException("Invalid transaction ID");
        }
        Transaction transaction = transactionDAO.getTransactionById(transactionId);

        if (transaction == null) {
            throw new IllegalArgumentException("Transaction not found");
        }
        return transaction;
    }

    /**
     * Retrieves all transactions associated with a bank account.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @return list of {Transaction} entries for the account
     * @throws IllegalArgumentException if {accountId} is less than or equal to 0
     */
    public List<Transaction> getTransactionsByAccountId(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        return transactionDAO.getTransactionsByAccountId(accountId);
    }

    /**
     * Retrieves all transactions across all accounts.
     *
     * @return list of all {Transaction} records
     */
    public List<Transaction> getAllTransactions() {
        return transactionDAO.getAllTransactions();
    }

    /**
     * Retrieves transactions for an account matching a normalized uppercase transaction type.
     *
     * @param accountId       bank account identifier (must be greater than 0)
     * @param transactionType non-blank transaction type (converted to uppercase before querying)
     * @return matching {Transaction} entries
     * @throws IllegalArgumentException if {accountId} is invalid or {transactionType} is null/blank
     */
    public List<Transaction> getTransactionsByType(int accountId, String transactionType) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (transactionType == null ||
                transactionType.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Transaction type is required"
            );
        }
        return transactionDAO.getTransactionsByType(
                accountId, transactionType.toUpperCase()
        );
    }

    /**
     * Retrieves transactions for an account within an inclusive/bounded date-time window.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @param startDate inclusive start timestamp (non-null)
     * @param endDate   inclusive end timestamp (non-null and not before {startDate})
     * @return matching {Transaction} entries
     * @throws IllegalArgumentException if {accountId} is invalid, dates are null, or {startDate} is after {endDate}
     */
    public List<Transaction> getTransactionsByDateRange(int accountId, LocalDateTime startDate, LocalDateTime endDate) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }
        return transactionDAO.getTransactionsByDateRange(
                accountId, startDate, endDate
        );
    }

    /**
     * Retrieves transactions for an account filtered by both normalized transaction type and date range.
     *
     * @param accountId       bank account identifier (must be greater than 0)
     * @param transactionType non-blank transaction type (converted to uppercase before querying)
     * @param startDate       start timestamp (non-null)
     * @param endDate         end timestamp (non-null and not before {@code startDate})
     * @return matching {Transaction} entries
     * @throws IllegalArgumentException if {accountId} is invalid, {transactionType} is missing,
     *                                  dates are null, or {startDate} is after {endDate}
     */
    public List<Transaction> getTransactionsByTypeAndDate(int accountId, String transactionType, LocalDateTime startDate, LocalDateTime endDate) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (transactionType == null ||
                transactionType.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Transaction type is required"
            );
        }
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }
        return transactionDAO.getTransactionsByTypeAndDate(
                accountId,
                transactionType.toUpperCase(),
                startDate,
                endDate
        );
    }
}