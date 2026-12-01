package DAO;

import Models.Transaction;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionDAO {

    public void addTransaction(Transaction transaction);

    public Transaction getTransactionById(int transactionId);

    public List<Transaction> getTransactionsByAccountId(int accountId);

    public List<Transaction> getAllTransactions();

    public List<Transaction> getTransactionsByType(int accountId, String transactionType);

    public void deposit(int accountId, double amount, Integer employeeId);

    public void withdraw(int accountId, double amount, Integer employeeId);

    public void transfer(int fromAccountId, int toAccountId, double amount, Integer employeeId);

    public List<Transaction> getTransactionsByDateRange(int accountId, LocalDateTime startDate, LocalDateTime endDate);

    public List<Transaction> getTransactionsByTypeAndDate(int accountId, String transactionType, LocalDateTime startDate, LocalDateTime endDate);
}

