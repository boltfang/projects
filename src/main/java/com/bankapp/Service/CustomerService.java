package Service;

import DAO.CustomerDAO;
import Models.Customer;
import com.bankapp.Config.PasswordUtil;
import java.util.List;

/**
 * Service layer for customer registration, PBKDF2-HMAC-SHA256 authentication,
 * profile queries, updates, and deletion backed by {CustomerDAO}.
 */
public class CustomerService {

    private CustomerDAO customerDAO;

    /**
     * Creates a {CustomerService} backed by the given DAO.
     *
     * @param customerDAO data access object used to persist and retrieve customer records
     */
    public CustomerService(CustomerDAO customerDAO) {
        this.customerDAO = customerDAO;
    }

    /**
     * Validates customer profile fields, hashes the password via {PasswordUtil},
     * and persists the new customer record.
     *
     * @param customer customer entity to register
     * @throws IllegalArgumentException if {customer} is null, required fields are missing,
     *                                  the email format is invalid, or the password is shorter than 8 characters
     */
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

    /**
     * Authenticates a customer by email and raw password using {PasswordUtil#verifyPassword}.
     *
     * @param email    customer email address (trimmed before lookup)
     * @param password plaintext password to verify against the stored hash
     * @return authenticated {Customer} record
     * @throws IllegalArgumentException if email/password are missing or credentials do not match
     */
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

    /**
     * Retrieves a customer record by ID.
     *
     * @param customerId customer identifier (must be greater than 0)
     * @return matching {Customer}
     * @throws IllegalArgumentException if {customerId} is invalid or no customer is found
     */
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

    /**
     * Retrieves all registered customers.
     *
     * @return list of all {Customer} records
     */
    public List<Customer> getAllCustomers() {
        return customerDAO.getAllCustomers();
    }

    /**
     * Validates and updates an existing customer record.
     *
     * @param customer customer entity with a valid ID to update
     * @throws IllegalArgumentException if {customer} is null or has an ID less than or equal to 0
     */
    public void updateCustomer(Customer customer) {
        if (customer == null || customer.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Invalid customer");
        }
        customerDAO.updateCustomer(customer);
    }

    /**
     * Deletes a customer record by ID.
     *
     * @param customerId customer identifier (must be greater than 0)
     * @throws IllegalArgumentException if {customerId} is less than or equal to 0
     */
    public void deleteCustomer(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        customerDAO.deleteCustomer(customerId);
    }
}