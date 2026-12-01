package Service;

import DAO.EmployeeDAO;
import Models.Employee;
import java.util.List;

public class EmployeeService {

    private EmployeeDAO employeeDAO;

    public EmployeeService(EmployeeDAO employeeDAO) {
        this.employeeDAO = employeeDAO;
    }

    public void registerEmployee(Employee employee) {
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }
        if (employee.getFirstName() == null || employee.getFirstName().trim().isEmpty()) {
            throw new IllegalArgumentException("First name is required");
        }
        if (employee.getLastName() == null || employee.getLastName().trim().isEmpty()) {
            throw new IllegalArgumentException("Last name is required");
        }
        if (employee.getEmail() == null || !employee.getEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Invalid email address");
        }
        if (employee.getPassword() == null || employee.getPassword().length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters"
            );
        }
        employeeDAO.registerEmployee(employee);
    }

    public Employee loginEmployee(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }

        Employee employee = employeeDAO.loginEmployee(email);

        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        return employee;
    }

    public Employee getEmployeeById(int employeeId) {
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee ID");
        }

        Employee employee = employeeDAO.getEmployeeById(employeeId);

        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        return employee;
    }

    public List<Employee> getAllEmployees() {
        return employeeDAO.getAllEmployees();
    }
}