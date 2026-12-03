package Service;

import com.bankapp.Config.PasswordUtil;
import com.bankapp.Service.ActivityLogService;
import com.bankapp.Service.EmployeeService;
import com.bankapp.Service.NoteService;

import DAO.EmployeeDAO;
import Models.Employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeServiceTest {

    private EmployeeDAO employeeDAO;
    private NoteService noteService;
    private ActivityLogService activityLogService;
    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeDAO = mock(EmployeeDAO.class);
        noteService = mock(NoteService.class);
        activityLogService = mock(ActivityLogService.class);
        employeeService = new EmployeeService(employeeDAO, noteService, activityLogService);
    }

    // REGISTER EMPLOYEE TESTS

    @Test
    void registerEmployee_validEmployee_success() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn("John");
        when(employee.getLastName()).thenReturn("Smith");
        when(employee.getEmail()).thenReturn("john@email.com");
        when(employee.getPassword()).thenReturn("password123");

        assertDoesNotThrow(() ->
                employeeService.registerEmployee(employee));

        verify(employeeDAO).registerEmployee(employee);
    }

    @Test
    void registerEmployee_nullEmployee_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.registerEmployee(null));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void registerEmployee_missingFirstName_throwsException() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn(" ");
        when(employee.getLastName()).thenReturn("Smith");

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.registerEmployee(employee));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void registerEmployee_missingLastName_throwsException() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn("John");
        when(employee.getLastName()).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.registerEmployee(employee));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void registerEmployee_invalidEmail_throwsException() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn("John");
        when(employee.getLastName()).thenReturn("Smith");
        when(employee.getEmail()).thenReturn("invalid-email");

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.registerEmployee(employee));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void registerEmployee_passwordTooShort_throwsException() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn("John");
        when(employee.getLastName()).thenReturn("Smith");
        when(employee.getEmail()).thenReturn("john@email.com");
        when(employee.getPassword()).thenReturn("1234567");

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.registerEmployee(employee));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void registerEmployee_passwordExactlyEightCharacters_success() {
        Employee employee = mock(Employee.class);

        when(employee.getFirstName()).thenReturn("John");
        when(employee.getLastName()).thenReturn("Smith");
        when(employee.getEmail()).thenReturn("john@email.com");
        when(employee.getPassword()).thenReturn("12345678");

        assertDoesNotThrow(() ->
                employeeService.registerEmployee(employee));

        verify(employeeDAO).registerEmployee(employee);
    }

    // LOGIN EMPLOYEE TESTS

    @Test
    void loginEmployee_validEmailAndPassword_returnsEmployee() {
        String rawPassword = "password123";
        Employee employee = mock(Employee.class);

        when(employee.getPassword()).thenReturn(PasswordUtil.hashPassword(rawPassword));
        when(employee.getRole()).thenReturn("EMPLOYEE");
        when(employeeDAO.loginEmployee("john@email.com"))
                .thenReturn(employee);

        Employee result =
                employeeService.loginEmployee("john@email.com", rawPassword);

        assertNotNull(result);
        assertEquals(employee, result);
    }

    @Test
    void loginEmployee_wrongPassword_throwsException() {
        Employee employee = mock(Employee.class);

        when(employee.getPassword()).thenReturn(PasswordUtil.hashPassword("password123"));
        when(employee.getRole()).thenReturn("EMPLOYEE");
        when(employeeDAO.loginEmployee("john@email.com"))
                .thenReturn(employee);

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.loginEmployee("john@email.com", "wrongpassword"));
    }

    @Test
    void loginEmployee_nonEmployeeRole_throwsSecurityException() {
        String rawPassword = "password123";
        Employee employee = mock(Employee.class);

        when(employee.getPassword()).thenReturn(PasswordUtil.hashPassword(rawPassword));
        when(employee.getRole()).thenReturn("CUSTOMER");
        when(employeeDAO.loginEmployee("john@email.com"))
                .thenReturn(employee);

        assertThrows(SecurityException.class,
                () -> employeeService.loginEmployee("john@email.com", rawPassword));
    }

    @Test
    void loginEmployee_nullEmail_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.loginEmployee(null, "password123"));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void loginEmployee_emptyEmail_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.loginEmployee(" ", "password123"));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void loginEmployee_employeeNotFound_throwsException() {
        when(employeeDAO.loginEmployee("unknown@email.com"))
                .thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.loginEmployee("unknown@email.com", "password123"));
    }

    // GET EMPLOYEE BY ID TESTS

    @Test
    void getEmployeeById_validId_returnsEmployee() {
        Employee employee = mock(Employee.class);

        when(employeeDAO.getEmployeeById(1)).thenReturn(employee);

        Employee result = employeeService.getEmployeeById(1);

        assertNotNull(result);
        assertEquals(employee, result);
    }

    @Test
    void getEmployeeById_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> employeeService.getEmployeeById(0));

        verifyNoInteractions(employeeDAO);
    }

    @Test
    void getEmployeeById_employeeNotFound_throwsException() {
        when(employeeDAO.getEmployeeById(99)).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> employeeService.getEmployeeById(99));
    }

    // GET ALL EMPLOYEES TESTS

    @Test
    void getAllEmployees_returnsEmployees() {
        List<Employee> employees = Arrays.asList(
                mock(Employee.class),
                mock(Employee.class)
        );

        when(employeeDAO.getAllEmployees()).thenReturn(employees);

        List<Employee> result = employeeService.getAllEmployees();

        assertEquals(2, result.size());
    }

    @Test
    void getAllEmployees_emptyList_returnsEmptyList() {
        when(employeeDAO.getAllEmployees())
                .thenReturn(Collections.emptyList());

        List<Employee> result = employeeService.getAllEmployees();

        assertTrue(result.isEmpty());
    }
}