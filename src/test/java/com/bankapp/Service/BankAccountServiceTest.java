package Service;

import com.bankapp.Service.EmployeeService;

import DAO.BankAccountDAO;
import Models.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BankAccountServiceTest {

    private BankAccountDAO bankAccountDAO;
    private BankAccountService bankAccountService;

    @BeforeEach
    void setUp() {
        bankAccountDAO = mock(BankAccountDAO.class);
        bankAccountService = new BankAccountService(bankAccountDAO);
    }

    @Test
    void createAccount_validAccount_success() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 500.00, "ACTIVE"
        );

        assertDoesNotThrow(() ->
                bankAccountService.createAccount(account));

        verify(bankAccountDAO).createAccount(account);
    }

    @Test
    void createAccount_nullAccount_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> bankAccountService.createAccount(null));

        verifyNoInteractions(bankAccountDAO);
    }

    @Test
    void createAccount_negativeBalance_throwsException() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", -100.00, "ACTIVE"
        );

        assertThrows(IllegalArgumentException.class,
                () -> bankAccountService.createAccount(account));

        verifyNoInteractions(bankAccountDAO);
    }

    @Test
    void getAccountById_validId_returnsAccount() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 500.00, "ACTIVE"
        );

        when(bankAccountDAO.getAccountById(1)).thenReturn(account);

        BankAccount result = bankAccountService.getAccountById(1);

        assertNotNull(result);
        assertEquals(1, result.getAccountId());
        verify(bankAccountDAO).getAccountById(1);
    }

    @Test
    void getAccountById_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> bankAccountService.getAccountById(0));

        verifyNoInteractions(bankAccountDAO);
    }

    @Test
    void getAccountById_accountNotFound_throwsException() {
        when(bankAccountDAO.getAccountById(99)).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> bankAccountService.getAccountById(99));
    }

    @Test
    void getAccountsByCustomerId_validId_returnsAccounts() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "SAVINGS", 1000.00, "ACTIVE"
        );

        when(bankAccountDAO.getAccountsByCustomerId(1))
                .thenReturn(Arrays.asList(account));

        List<BankAccount> result =
                bankAccountService.getAccountsByCustomerId(1);

        assertEquals(1, result.size());
        verify(bankAccountDAO).getAccountsByCustomerId(1);
    }

    @Test
    void getAllAccounts_returnsAccounts() {
        List<BankAccount> accounts = Arrays.asList(
                new BankAccount(1, 1, "111", "CHECKING", 500, "ACTIVE"),
                new BankAccount(2, 2, "222", "SAVINGS", 1000, "ACTIVE")
        );

        when(bankAccountDAO.getAllAccounts()).thenReturn(accounts);

        List<BankAccount> result = bankAccountService.getAllAccounts();

        assertEquals(2, result.size());
    }

    @Test
    void updateAccount_validAccount_success() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 500.00, "ACTIVE"
        );

        assertDoesNotThrow(() ->
                bankAccountService.updateAccount(account));

        verify(bankAccountDAO).updateAccount(account);
    }

    @Test
    void updateAccount_invalidAccount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> bankAccountService.updateAccount(null));

        verifyNoInteractions(bankAccountDAO);
    }

    @Test
    void closeAccount_activeAccountWithZeroBalance_success() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 0.00, "ACTIVE"
        );

        when(bankAccountDAO.getAccountById(1)).thenReturn(account);

        assertDoesNotThrow(() -> bankAccountService.closeAccount(1));

        verify(bankAccountDAO).closeAccount(1);
    }

    @Test
    void closeAccount_nonZeroBalance_throwsException() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 100.00, "ACTIVE"
        );

        when(bankAccountDAO.getAccountById(1)).thenReturn(account);

        assertThrows(IllegalArgumentException.class,
                () -> bankAccountService.closeAccount(1));

        verify(bankAccountDAO, never()).closeAccount(1);
    }

    @Test
    void freezeAccount_activeAccount_success() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 500.00, "ACTIVE"
        );

        when(bankAccountDAO.getAccountById(1)).thenReturn(account);

        assertDoesNotThrow(() -> bankAccountService.freezeAccount(1));

        verify(bankAccountDAO).freezeAccount(1);
    }

    @Test
    void unfreezeAccount_frozenAccount_success() {
        BankAccount account = new BankAccount(
                1, 1, "123456789", "CHECKING", 500.00, "FROZEN"
        );

        when(bankAccountDAO.getAccountById(1)).thenReturn(account);

        assertDoesNotThrow(() -> bankAccountService.unfreezeAccount(1));

        verify(bankAccountDAO).unfreezeAccount(1);
    }
}