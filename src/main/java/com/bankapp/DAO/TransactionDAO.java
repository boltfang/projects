package DAO;

import Models.Transaction;
import java.util.List;

public interface TransactionDAO {

    public void addTransaction(Transaction transaction);

    public Transaction getTransactionById(int transactionId);

    public List<Transaction> getTransactionsByAccountId(int accountId);

    public List<Transaction> getAllTransactions();

    public List<Transaction> getTransactionsByType(int accountId, String transactionType);

}

