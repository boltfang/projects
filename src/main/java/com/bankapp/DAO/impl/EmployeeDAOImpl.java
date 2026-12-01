package DAO.impl;

import DAO.EmployeeDAO;
import Models.Employee;
import com.bankapp.Config.ConnectionUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAOImpl implements EmployeeDAO {
    @Override
    public void registerEmployee(Employee employee) {
        //creating my sql statement
        String sql = "INSERT INTO employees " + "(first_name, last_name, email, password) " +
                "VALUES (?, ?, ?, ?)";

        //establishing connection with a try with resources
        try (Connection connection = ConnectionUtil.getConnection();
             //creating a prepared statement to accept ? marks
             PreparedStatement statement = connection.prepareStatement(sql)) {

            //binding the values
            statement.setString(1, employee.getFirstName());
            statement.setString(2, employee.getLastName());
            statement.setString(3, employee.getEmail());
            statement.setString(4, employee.getPassword());

            //execute statement
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error registering employee", e);
        }
    }

    @Override
    public Employee loginEmployee(String email) {
        String sql = "SELECT * FROM employees WHERE email = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return employeeMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding employee", e);
        }
        return null;
    }

    @Override
    public Employee getEmployeeById(int employeeId) {
        String sql = "SELECT * FROM employees WHERE employee_id = ?";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return employeeMap(result);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving employee", e);
        }
        return null;
    }

    @Override
    public List<Employee> getAllEmployees() {
        List<Employee> employees = new ArrayList<>();

        String sql = "SELECT * FROM employees ORDER BY employee_id";

        try (Connection connection = ConnectionUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                employees.add(employeeMap(result));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving employees", e);
        }
        return employees;
    }
    private Employee employeeMap(ResultSet result) throws SQLException {
        return new Employee(
                result.getInt("employee_id"),
                result.getString("first_name"),
                result.getString("last_name"),
                result.getString("email"),
                result.getString("password")
        );
    }
}
