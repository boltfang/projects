package DAO;

import Models.Employee;
import java.util.List;

public interface EmployeeDAO {

    public void registerEmployee(Employee employee);

    public Employee loginEmployee(String email);

    public Employee getEmployeeById(int employeeId);

    public List<Employee> getAllEmployees();

}