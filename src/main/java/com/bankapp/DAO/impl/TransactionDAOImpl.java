package DAO.impl;

import DAO.TransactionDAO;
import Models.Transaction;
import Util.ConnectionUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
