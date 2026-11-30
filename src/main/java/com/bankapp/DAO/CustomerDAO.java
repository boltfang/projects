package DAO;

import Models.Customer;
import java.util.List;

public interface CustomerDAO {

    public void registerCustomer(Customer customer);

    public Customer loginCustomer(String email);

    public Customer getCustomerById(int customerId);

    public List<Customer> getAllCustomers();

    public void updateCustomer(Customer customer);

    public void deleteCustomer(int customerId);
}

