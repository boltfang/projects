package DAO.impl;

import DAO.TransactionDAO;
import Models.Transaction;
import com.bankapp.Config.ConnectionUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAOImpl implements TransactionDAO {
    @Override
    public void addTransaction(Transaction transaction) {
        //creating my sql statement
        String sql = "INSERT INTO transactions " + "(account_id, employee_id, transaction_type, amount, result, transaction_date) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        //establishing connection with a try with resources
        try (Connection connection = ConnectionUtil.getConnection();
             //creating a prepared statement to accept ? marks
             PreparedStatement statement = connection.prepareStatement(sql)) {

            //binding the values
            statement.setInt(1, transaction.getAccountId());

            //if no employee helped with the transaction set to null but if they did add their employee id number
            if (transaction.getEmployeeId() == 0) {
                statement.setNull(2, java.sql.Types.INTEGER);
            } else {
                statement.setInt(2, transaction.getEmployeeId());
            }

            statement.setString(3, transaction.getTransactionType());
            statement.setDouble(4, transaction.getAmount());
            statement.setDouble(5, transaction.getResult());

            statement.setTimestamp(6, java.sql.Timestamp.valueOf(transaction.getDate())
            );
            //execute statement
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Error adding transaction", e);
        }
    }

    @Override
    public Transaction getTransactionById(int transactionId) {
        String sql = "SELECT * FROM transactions WHERE transaction_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, transactionId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return transactionMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving transaction", e);
        }

        return null;
    }

    @Override
    public List<Transaction> getTransactionsByAccountId(int accountId) {
        List<Transaction> transactions = new ArrayList<>();

        String sql = "SELECT * FROM transactions " +
                "WHERE account_id = ? ORDER BY transaction_date DESC";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(transactionMap(result));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving account transactions", e);
        }
        return transactions;
    }

    @Override
    public List<Transaction> getTransactionsByDateRange(int accountId, LocalDateTime startDate, LocalDateTime endDate) {

        List<Transaction> transactions = new ArrayList<>();

        String sql = "SELECT * FROM transactions " + "WHERE account_id = ? " + "AND transaction_date BETWEEN ? AND ? " + "ORDER BY transaction_date DESC";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);
            statement.setTimestamp(2, java.sql.Timestamp.valueOf(startDate));
            statement.setTimestamp(3, java.sql.Timestamp.valueOf(endDate));

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    transactions.add(transactionMap(result));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving transaction history", e);
        }

        return transactions;
    }

    @Override
    public List<Transaction> getTransactionsByTypeAndDate(int accountId, String transactionType, LocalDateTime startDate, LocalDateTime endDate) {
        List<Transaction> transactions = new ArrayList<>();

        String sql = "SELECT * FROM transactions " + "WHERE account_id = ? " + "AND transaction_type = ? " + "AND transaction_date BETWEEN ? AND ? " + "ORDER BY transaction_date DESC";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);
            statement.setString(2, transactionType);
            statement.setTimestamp(3, java.sql.Timestamp.valueOf(startDate));
            statement.setTimestamp(4, java.sql.Timestamp.valueOf(endDate));

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    transactions.add(transactionMap(result));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error filtering transactions by type and date", e
            );
        }
        return transactions;
    }

    @Override
    public List<Transaction> getAllTransactions() {
        List<Transaction> transactions = new ArrayList<>();

        String sql = "SELECT * FROM transactions ORDER BY transaction_date DESC";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                transactions.add(transactionMap(result));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving transactions", e);
        }
        return transactions;
    }

    @Override
    public List<Transaction> getTransactionsByType(int accountId, String transactionType) {

            List<Transaction> transactions = new ArrayList<>();

            String sql = "SELECT * FROM transactions " +
                    "WHERE account_id = ? AND transaction_type = ? " +
                    "ORDER BY transaction_date DESC";

            try (Connection connection = ConnectionUtil.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, accountId);
                statement.setString(2, transactionType);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        transactions.add(transactionMap(result));
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException("Error filtering transactions", e);
            }
            return transactions;
    }

    @Override
    public void deposit(int accountId, double amount, Integer employeeId) {

        String updateBalanceSQL = "UPDATE accounts SET balance = balance + ? " + "WHERE account_id = ? AND status = 'ACTIVE'";

        String getBalanceSQL = "SELECT balance FROM accounts WHERE account_id = ?";

        String insertTransactionSQL = "INSERT INTO transactions " + "(account_id, employee_id, transaction_type, amount, result) " + "VALUES (?, ?, 'DEPOSIT', ?, ?)";

        try (Connection connection = ConnectionUtil.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(updateBalanceSQL)) {

                    statement.setDouble(1, amount);
                    statement.setInt(2, accountId);

                    int rowsUpdated = statement.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException(
                                "Account not found or account is not active."
                        );
                    }
                }
                double newBalance;

                try (PreparedStatement statement =
                             connection.prepareStatement(getBalanceSQL)) {

                    statement.setInt(1, accountId);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {
                            newBalance = result.getDouble("balance");
                        } else {
                            throw new RuntimeException("Account not found.");
                        }
                    }
                }
                try (PreparedStatement statement =
                             connection.prepareStatement(insertTransactionSQL)) {

                    statement.setInt(1, accountId);

                    if (employeeId == null || employeeId == 0) {
                        statement.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(2, employeeId);
                    }

                    statement.setDouble(3, amount);
                    statement.setDouble(4, newBalance);

                    statement.executeUpdate();
                }
                connection.commit();

            } catch (Exception e) {

                connection.rollback();

                throw new RuntimeException(
                        "Deposit failed. Transaction rolled back.", e
                );
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error processing deposit", e);
        }
    }

    @Override
    public void withdraw(int accountId, double amount, Integer employeeId) {
        if (amount <= 0 || Double.isInfinite(amount)) {
            throw new IllegalArgumentException(
                    "Withdrawal amount must be greater than zero."
            );
        }

        String updateBalanceSQL = "UPDATE accounts SET balance = balance - ? " + "WHERE account_id = ? AND status = 'ACTIVE' AND balance >= ?";

        String getBalanceSQL = "SELECT balance FROM accounts WHERE account_id = ?";

        String insertTransactionSQL = "INSERT INTO transactions " + "(account_id, employee_id, transaction_type, amount, result) " + "VALUES (?, ?, 'WITHDRAWAL', ?, ?)";

        try (Connection connection = ConnectionUtil.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(updateBalanceSQL)) {

                    statement.setDouble(1, amount);
                    statement.setInt(2, accountId);
                    statement.setDouble(3, amount);

                    int rowsUpdated = statement.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException(
                                "Withdrawal failed. Account may not exist, " +
                                        "may be frozen, or may have insufficient funds."
                        );
                    }
                }

                double newBalance;

                try (PreparedStatement statement =
                             connection.prepareStatement(getBalanceSQL)) {

                    statement.setInt(1, accountId);

                    try (ResultSet result = statement.executeQuery()) {

                        if (result.next()) {
                            newBalance = result.getDouble("balance");
                        } else {
                            throw new RuntimeException("Account not found.");
                        }
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(insertTransactionSQL)) {

                    statement.setInt(1, accountId);

                    if (employeeId == null || employeeId == 0) {
                        statement.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(2, employeeId);
                    }

                    statement.setDouble(3, amount);
                    statement.setDouble(4, newBalance);

                    statement.executeUpdate();
                }

                connection.commit();

            } catch (Exception e) {

                connection.rollback();

                throw new RuntimeException(
                        "Withdrawal failed. Transaction rolled back.", e
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error processing withdrawal", e);
        }
    }

    @Override
    public void transfer(int fromAccountId, int toAccountId, double amount, Integer employeeId) {
        String withdrawSQL = "UPDATE accounts SET balance = balance - ? " +
                "WHERE account_id = ? AND status = 'ACTIVE' AND balance >= ?";

        String depositSQL = "UPDATE accounts SET balance = balance + ? " +
                "WHERE account_id = ? AND status = 'ACTIVE'";

        String getBalanceSQL = "SELECT balance FROM accounts WHERE account_id = ?";

        String insertTransactionSQL = "INSERT INTO transactions " +
                "(account_id, employee_id, transaction_type, amount, result) " +
                "VALUES (?, ?, ?, ?, ?)";

        if (amount <= 0 || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("Transfer amount must be positive.");
        }

        if (fromAccountId == toAccountId) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }

        try (Connection connection = ConnectionUtil.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(withdrawSQL)) {

                    statement.setDouble(1, amount);
                    statement.setInt(2, fromAccountId);
                    statement.setDouble(3, amount);

                    int rowsUpdated = statement.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException(
                                "Sender account not found, inactive, or insufficient funds."
                        );
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(depositSQL)) {

                    statement.setDouble(1, amount);
                    statement.setInt(2, toAccountId);

                    int rowsUpdated = statement.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException(
                                "Recipient account not found or inactive."
                        );
                    }
                }

                double senderBalance;

                try (PreparedStatement statement =
                             connection.prepareStatement(getBalanceSQL)) {

                    statement.setInt(1, fromAccountId);

                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        senderBalance = result.getDouble("balance");
                    }
                }
                double recipientBalance;

                try (PreparedStatement statement =
                             connection.prepareStatement(getBalanceSQL)) {

                    statement.setInt(1, toAccountId);

                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        recipientBalance = result.getDouble("balance");
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(insertTransactionSQL)) {

                    statement.setInt(1, fromAccountId);

                    if (employeeId == null || employeeId == 0) {
                        statement.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(2, employeeId);
                    }

                    statement.setString(3, "TRANSFER_OUT");
                    statement.setDouble(4, amount);
                    statement.setDouble(5, senderBalance);

                    statement.executeUpdate();

                    // Recipient's transaction
                    statement.setInt(1, toAccountId);

                    if (employeeId == null || employeeId == 0) {
                        statement.setNull(2, java.sql.Types.INTEGER);
                    } else {
                        statement.setInt(2, employeeId);
                    }

                    statement.setString(3, "TRANSFER_IN");
                    statement.setDouble(4, amount);
                    statement.setDouble(5, recipientBalance);

                    statement.executeUpdate();
                }

                connection.commit();

            } catch (Exception e) {

                connection.rollback();

                throw new RuntimeException(
                        "Transfer failed. Transaction rolled back.", e
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error processing transfer", e);
        }
    }

    private Transaction transactionMap(ResultSet result)
            throws SQLException {

        return new Transaction(
                result.getInt("transaction_id"),
                result.getInt("account_id"),
                result.getInt("employee_id"),
                result.getString("transaction_type"),
                result.getDouble("amount"),
                result.getDouble("result"),
                result.getTimestamp("transaction_date").toLocalDateTime()
        );
    }
}
