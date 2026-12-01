package Service;

import DAO.TransactionDAO;
import DAO.BankAccountDAO;
import Models.Transaction;
import Models.BankAccount;
import java.util.List;
import java.time.LocalDateTime;


public class TransactionService {

    private TransactionDAO transactionDAO;
    private BankAccountDAO bankAccountDAO;

    public TransactionService(TransactionDAO transactionDAO, BankAccountDAO bankAccountDAO) {
        this.transactionDAO = transactionDAO;
        this.bankAccountDAO = bankAccountDAO;
    }
    public void deposit(int accountId, double amount, Integer employeeId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        transactionDAO.deposit(accountId, amount, employeeId);
    }
    public void withdraw(int accountId, double amount, Integer employeeId) {

        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        transactionDAO.withdraw(accountId, amount, employeeId);
    }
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

    public List<Transaction> getTransactionsByAccountId(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        return transactionDAO.getTransactionsByAccountId(accountId);
    }

    public List<Transaction> getAllTransactions() {
        return transactionDAO.getAllTransactions();
    }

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