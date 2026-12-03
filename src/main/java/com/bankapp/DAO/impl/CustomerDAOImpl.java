package DAO.impl;

import DAO.CustomerDAO;
import Models.Customer;
import com.bankapp.Config.ConnectionUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAOImpl implements CustomerDAO {

    @Override
    public void registerCustomer(Customer customer) {
        //creating my sql statement
        String sql = "INSERT INTO customers " + "(first_name, last_name, email, password, address) " +
                "VALUES (?, ?, ?, ?, ?)";

        //establishing connection with a try with resources
        try (Connection connection = ConnectionUtil.getConnection();
             //creating a prepared statement to accept ? marks
             PreparedStatement statement = connection.prepareStatement(sql)) {

            //binding the values
            statement.setString(1, customer.getFirstName());
            statement.setString(2, customer.getLastName());
            statement.setString(3, customer.getEmail());
            statement.setString(4, customer.getPassword());
            statement.setString(5, customer.getAddress());

            //execute statement
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error registering customer", e);
        }
    }

    @Override
    public Customer loginCustomer(String email) {
        String sql = "SELECT * FROM customers WHERE email = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return customerMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding customer", e);
        }
        return null;
    }

    @Override
    public Customer getCustomerById(int customerId) {
        String sql = "SELECT * FROM customers WHERE customer_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return customerMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving customer", e);
        }
        return null;
    }

    @Override
    public List<Customer> getAllCustomers() {
        List<Customer> customers = new ArrayList<>();

        String sql = "SELECT * FROM customers";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                customers.add(customerMap(result));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving customers", e);
        }
        return customers;
    }

    @Override
    public void updateCustomer(Customer customer) {
        String sql = "UPDATE customers SET first_name = ?, " +
                "last_name = ?, email = ?, password = ?, address = ? " +
                "WHERE customer_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customer.getFirstName());
            statement.setString(2, customer.getLastName());
            statement.setString(3, customer.getEmail());
            statement.setString(4, customer.getPassword());
            statement.setString(5, customer.getAddress());
            statement.setInt(6, customer.getCustomerId());

            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error updating customer", e);
        }
    }

    @Override
    public void deleteCustomer(int customerId) {
        String sql = "DELETE FROM customers WHERE customer_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting customer", e);
        }
    }
    private Customer customerMap(ResultSet result) throws SQLException {
        return new Customer(
                result.getInt("customer_id"),
                result.getString("first_name"),
                result.getString("last_name"),
                result.getString("email"),
                result.getString("password"),
                result.getString("address")
        );
    }
}
