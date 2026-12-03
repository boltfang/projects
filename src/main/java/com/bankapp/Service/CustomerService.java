package Service;

import DAO.CustomerDAO;
import Models.Customer;
import com.bankapp.Config.PasswordUtil;
import java.util.List;

public class CustomerService {

    private CustomerDAO customerDAO;

    public CustomerService(CustomerDAO customerDAO) {
        this.customerDAO = customerDAO;
    }

    public void registerCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }
        if (customer.getFirstName() == null || customer.getFirstName().trim().isEmpty()) {
            throw new IllegalArgumentException("First name is required");
        }
        if (customer.getLastName() == null || customer.getLastName().trim().isEmpty()) {
            throw new IllegalArgumentException("Last name is required");
        }
        if (customer.getEmail() == null || !customer.getEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Invalid email address");
        }
        if (customer.getPassword() == null || customer.getPassword().length() < 8) {
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        }
        customer.setPassword(PasswordUtil.hashPassword(customer.getPassword()));
        customerDAO.registerCustomer(customer);
    }

    public Customer loginCustomer(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }
        Customer customer = customerDAO.loginCustomer(email.trim());
        if (customer == null || !PasswordUtil.verifyPassword(password, customer.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return customer;
    }

    public Customer getCustomerById(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        Customer customer = customerDAO.getCustomerById(customerId);

        if (customer == null) {
            throw new IllegalArgumentException("Customer not found");
        }
        return customer;
    }

    public List<Customer> getAllCustomers() {
        return customerDAO.getAllCustomers();
    }

    public void updateCustomer(Customer customer) {
        if (customer == null || customer.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Invalid customer");
        }
        customerDAO.updateCustomer(customer);
    }

    public void deleteCustomer(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        customerDAO.deleteCustomer(customerId);
    }
}
