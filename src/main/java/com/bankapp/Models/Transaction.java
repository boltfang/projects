package Models;

import java.time.LocalDateTime;

public class Transaction {
    private int transactionId;
    private int accountId;
    private int EmpIdThatInitiated;
    private String transactionType;
    private double amount;
    private double result;
    private LocalDateTime date;

    public Transaction(int transactionId, int accountId, int EmpIdThatInitiated, String transactionType, double amount, double result, LocalDateTime date) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.EmpIdThatInitiated = EmpIdThatInitiated;
        this.transactionType = transactionType;
        this.amount = amount;
        this.result = result;
        this.date = date;

    }

    public int getTransactionId() {
        return transactionId;
    }
    public int getAccountId() {
        return accountId;
    }
    public int getEmployeeId() {
        return EmpIdThatInitiated;
    }
    public String getTransactionType() {
        return transactionType;
    }
    public double getAmount() {
        return amount;
    }
    public double getResult() {
        return result;
    }
    public LocalDateTime getDate() {
        return date;
    }
}
