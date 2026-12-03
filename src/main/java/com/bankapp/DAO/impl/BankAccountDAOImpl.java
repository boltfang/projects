package DAO.impl;

import DAO.BankAccountDAO;
import Models.BankAccount;
import com.bankapp.Config.ConnectionUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BankAccountDAOImpl implements BankAccountDAO {
    @Override
    public void createAccount(BankAccount account) {
        //creating my sql statement
        String sql = "INSERT INTO accounts " + "(customer_id, account_number, account_type, balance, status) " +
                "VALUES (?, ?, ?, ?, ?)";

        //establishing connection with a try with resources
        try (Connection connection = ConnectionUtil.getConnection();
             //creating a prepared statement to accept ? marks
             PreparedStatement statement = connection.prepareStatement(sql)) {

            //binding the values
            statement.setInt(1, account.getCustomerId());
            statement.setString(2, account.getAccountNumber());
            statement.setString(3, account.getAccountType());
            statement.setDouble(4, account.getBalance());
            statement.setString(5, account.getStatus());

            //execute statement
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Error creating bank account", e);
        }
    }

    @Override
    public BankAccount getAccountById(int accountId) {
        String sql = "SELECT * FROM accounts WHERE account_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return bankAccountMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving bank account", e);
        }
        return null;
    }

    @Override
    public List<BankAccount> getAccountsByCustomerId(int customerId) {
        List<BankAccount> accounts = new ArrayList<>();

        String sql = "SELECT * FROM accounts WHERE customer_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    accounts.add(bankAccountMap(result));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving customer accounts", e);
        }
        return accounts;
    }

    @Override
    public List<BankAccount> getAllAccounts() {
        List<BankAccount> accounts = new ArrayList<>();

        String sql = "SELECT * FROM accounts ORDER BY account_id";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                accounts.add(bankAccountMap(result));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving accounts", e);
        }
        return accounts;
    }

    @Override
    public void updateAccount(BankAccount account) {
        String sql = "UPDATE accounts SET account_type = ?, " + "balance = ?, status = ? WHERE account_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, account.getAccountType());
            statement.setDouble(2, account.getBalance());
            statement.setString(3, account.getStatus());
            statement.setInt(4, account.getAccountId());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Error updating account", e);
        }
    }

    @Override
    public void closeAccount(int accountId) {
        String sql = "UPDATE accounts SET status = 'CLOSED' " + "WHERE account_id = ? AND balance = 0 " +
                "AND status = 'ACTIVE'";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new RuntimeException(
                        "Account cannot be closed. Check its balance and status."
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error closing account", e);
        }
    }

    @Override
    public void freezeAccount(int accountId) {
        String sql = "UPDATE accounts SET status = 'FROZEN' " +
                "WHERE account_id = ? AND status = 'ACTIVE'";

        updateAccountStatus(sql, accountId, "freeze");
    }

    @Override
    public void unfreezeAccount(int accountId) {
        String sql = "UPDATE accounts SET status = 'ACTIVE' " + "WHERE account_id = ? AND status = 'FROZEN'";

        updateAccountStatus(sql, accountId, "unfreeze");
    }
    private void updateAccountStatus(
            String sql, int accountId, String action) {

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, accountId);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new RuntimeException(
                        "Account could not be " + action + "d. Check its current status."
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error updating account status", e);
        }
    }
    private BankAccount bankAccountMap(ResultSet result)
            throws SQLException {

        return new BankAccount(
                result.getInt("account_id"),
                result.getInt("customer_id"),
                result.getString("account_Number"),
                result.getString("account_type"),
                result.getDouble("balance"),
                result.getString("status")
        );
    }
}
