package Service;

import DAO.CustomerDAO;
import Models.Customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerServiceTest {

    private CustomerDAO customerDAO;
    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerDAO = mock(CustomerDAO.class);
        customerService = new CustomerService(customerDAO);
    }

    // REGISTER CUSTOMER TESTS

    @Test
    void registerCustomer_validCustomer_success() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn("John");
        when(customer.getLastName()).thenReturn("Smith");
        when(customer.getEmail()).thenReturn("john@email.com");
        when(customer.getPassword()).thenReturn("password123");

        assertDoesNotThrow(() ->
                customerService.registerCustomer(customer));

        verify(customerDAO).registerCustomer(customer);
    }

    @Test
    void registerCustomer_nullCustomer_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.registerCustomer(null));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void registerCustomer_missingFirstName_throwsException() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn(" ");
        when(customer.getLastName()).thenReturn("Smith");
        when(customer.getEmail()).thenReturn("john@email.com");
        when(customer.getPassword()).thenReturn("password123");

        assertThrows(IllegalArgumentException.class,
                () -> customerService.registerCustomer(customer));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void registerCustomer_missingLastName_throwsException() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn("John");
        when(customer.getLastName()).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> customerService.registerCustomer(customer));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void registerCustomer_invalidEmail_throwsException() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn("John");
        when(customer.getLastName()).thenReturn("Smith");
        when(customer.getEmail()).thenReturn("invalid-email");
        when(customer.getPassword()).thenReturn("password123");

        assertThrows(IllegalArgumentException.class,
                () -> customerService.registerCustomer(customer));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void registerCustomer_passwordTooShort_throwsException() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn("John");
        when(customer.getLastName()).thenReturn("Smith");
        when(customer.getEmail()).thenReturn("john@email.com");
        when(customer.getPassword()).thenReturn("1234567");

        assertThrows(IllegalArgumentException.class,
                () -> customerService.registerCustomer(customer));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void registerCustomer_passwordExactlyEightCharacters_success() {
        Customer customer = mock(Customer.class);

        when(customer.getFirstName()).thenReturn("John");
        when(customer.getLastName()).thenReturn("Smith");
        when(customer.getEmail()).thenReturn("john@email.com");
        when(customer.getPassword()).thenReturn("12345678");

        assertDoesNotThrow(() ->
                customerService.registerCustomer(customer));

        verify(customerDAO).registerCustomer(customer);
    }

    // LOGIN CUSTOMER TESTS

    @Test
    void loginCustomer_validEmailAndPassword_returnsCustomer() {
        String rawPassword = "password123";
        Customer customer = mock(Customer.class);
        when(customer.getPassword()).thenReturn(com.bankapp.Config.PasswordUtil.hashPassword(rawPassword));
        when(customerDAO.loginCustomer("john@email.com")).thenReturn(customer);

        Customer result = customerService.loginCustomer("john@email.com", rawPassword);

        assertNotNull(result);
        assertEquals(customer, result);
    }

    @Test
    void loginCustomer_wrongPassword_throwsException() {
        Customer customer = mock(Customer.class);
        when(customer.getPassword()).thenReturn(com.bankapp.Config.PasswordUtil.hashPassword("password123"));
        when(customerDAO.loginCustomer("john@email.com")).thenReturn(customer);

        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer("john@email.com", "wrongpassword"));
    }

    @Test
    void loginCustomer_nullEmail_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer(null, "password123"));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void loginCustomer_emptyEmail_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer(" ", "password123"));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void loginCustomer_nullOrBlankPassword_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer("john@email.com", null));
        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer("john@email.com", ""));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void loginCustomer_customerNotFound_throwsException() {
        when(customerDAO.loginCustomer("unknown@email.com")).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> customerService.loginCustomer("unknown@email.com", "password123"));
    }

    // GET CUSTOMER BY ID TESTS

    @Test
    void getCustomerById_validId_returnsCustomer() {
        Customer customer = mock(Customer.class);

        when(customerDAO.getCustomerById(1)).thenReturn(customer);

        Customer result = customerService.getCustomerById(1);

        assertNotNull(result);
        assertEquals(customer, result);
    }

    @Test
    void getCustomerById_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.getCustomerById(0));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void getCustomerById_customerNotFound_throwsException() {
        when(customerDAO.getCustomerById(99)).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> customerService.getCustomerById(99));
    }

    // GET ALL CUSTOMERS TESTS

    @Test
    void getAllCustomers_returnsCustomers() {
        List<Customer> customers = Arrays.asList(
                mock(Customer.class),
                mock(Customer.class)
        );

        when(customerDAO.getAllCustomers()).thenReturn(customers);

        List<Customer> result = customerService.getAllCustomers();

        assertEquals(2, result.size());
    }

    @Test
    void getAllCustomers_emptyList_returnsEmptyList() {
        when(customerDAO.getAllCustomers())
                .thenReturn(Collections.emptyList());

        List<Customer> result = customerService.getAllCustomers();

        assertTrue(result.isEmpty());
    }

    // UPDATE CUSTOMER TESTS

    @Test
    void updateCustomer_validCustomer_success() {
        Customer customer = mock(Customer.class);

        when(customer.getCustomerId()).thenReturn(1);

        assertDoesNotThrow(() ->
                customerService.updateCustomer(customer));

        verify(customerDAO).updateCustomer(customer);
    }

    @Test
    void updateCustomer_nullCustomer_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.updateCustomer(null));

        verifyNoInteractions(customerDAO);
    }

    @Test
    void updateCustomer_invalidId_throwsException() {
        Customer customer = mock(Customer.class);

        when(customer.getCustomerId()).thenReturn(0);

        assertThrows(IllegalArgumentException.class,
                () -> customerService.updateCustomer(customer));

        verifyNoInteractions(customerDAO);
    }

    // DELETE CUSTOMER TESTS

    @Test
    void deleteCustomer_validId_success() {
        assertDoesNotThrow(() ->
                customerService.deleteCustomer(1));

        verify(customerDAO).deleteCustomer(1);
    }

    @Test
    void deleteCustomer_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.deleteCustomer(-1));

        verifyNoInteractions(customerDAO);
    }
}