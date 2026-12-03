package Service;

import DAO.TransactionDAO;
import DAO.BankAccountDAO;
import Models.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionServiceTest {

    private TransactionDAO transactionDAO;
    private BankAccountDAO bankAccountDAO;
    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionDAO = mock(TransactionDAO.class);
        bankAccountDAO = mock(BankAccountDAO.class);

        transactionService = new TransactionService(
                transactionDAO, bankAccountDAO
        );
    }

    // DEPOSIT TESTS

    @Test
    void deposit_validAmount_success() {
        assertDoesNotThrow(() ->
                transactionService.deposit(1, 100.00, 1));

        verify(transactionDAO).deposit(1, 100.00, 1);
    }

    @Test
    void deposit_invalidAccountId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(0, 100, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void deposit_negativeAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1, -100, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void deposit_zeroAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1, 0, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void deposit_nanAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(1, Double.NaN, 1));

        verifyNoInteractions(transactionDAO);
    }

    // WITHDRAW TESTS

    @Test
    void withdraw_validAmount_success() {
        assertDoesNotThrow(() ->
                transactionService.withdraw(1, 50.00, 1));

        verify(transactionDAO).withdraw(1, 50.00, 1);
    }

    @Test
    void withdraw_invalidAccountId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(-1, 50, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void withdraw_negativeAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(1, -50, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void withdraw_infiniteAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.withdraw(1, Double.POSITIVE_INFINITY, 1));

        verifyNoInteractions(transactionDAO);
    }

    // TRANSFER TESTS

    @Test
    void transfer_validTransfer_success() {
        assertDoesNotThrow(() ->
                transactionService.transfer(1, 2, 100, 1));

        verify(transactionDAO).transfer(1, 2, 100, 1);
    }

    @Test
    void transfer_invalidFromAccount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(0, 2, 100, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void transfer_invalidToAccount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1, 0, 100, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void transfer_sameAccount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1, 1, 100, 1));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void transfer_invalidAmount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.transfer(1, 2, -100, 1));

        verifyNoInteractions(transactionDAO);
    }

    // ADD TRANSACTION TESTS

    @Test
    void addTransaction_validTransaction_success() {
        Transaction transaction = mock(Transaction.class);

        when(transaction.getAmount()).thenReturn(100.00);
        when(transaction.getTransactionType()).thenReturn("DEPOSIT");

        assertDoesNotThrow(() ->
                transactionService.addTransaction(transaction));

        verify(transactionDAO).addTransaction(transaction);
    }

    @Test
    void addTransaction_nullTransaction_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.addTransaction(null));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void addTransaction_negativeAmount_throwsException() {
        Transaction transaction = mock(Transaction.class);

        when(transaction.getAmount()).thenReturn(-50.00);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.addTransaction(transaction));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void addTransaction_missingType_throwsException() {
        Transaction transaction = mock(Transaction.class);

        when(transaction.getAmount()).thenReturn(100.00);
        when(transaction.getTransactionType()).thenReturn(" ");

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.addTransaction(transaction));

        verifyNoInteractions(transactionDAO);
    }

    // GET TRANSACTION BY ID TESTS

    @Test
    void getTransactionById_validId_returnsTransaction() {
        Transaction transaction = mock(Transaction.class);

        when(transactionDAO.getTransactionById(1))
                .thenReturn(transaction);

        Transaction result =
                transactionService.getTransactionById(1);

        assertNotNull(result);
        assertEquals(transaction, result);
    }

    @Test
    void getTransactionById_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransactionById(0));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void getTransactionById_notFound_throwsException() {
        when(transactionDAO.getTransactionById(99)).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransactionById(99));
    }

    // GET TRANSACTIONS BY ACCOUNT TESTS

    @Test
    void getTransactionsByAccountId_validId_returnsTransactions() {
        List<Transaction> transactions =
                Arrays.asList(mock(Transaction.class),
                        mock(Transaction.class));

        when(transactionDAO.getTransactionsByAccountId(1))
                .thenReturn(transactions);

        List<Transaction> result =
                transactionService.getTransactionsByAccountId(1);

        assertEquals(2, result.size());
    }

    @Test
    void getTransactionsByAccountId_invalidId_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransactionsByAccountId(-1));

        verifyNoInteractions(transactionDAO);
    }

    // GET ALL TRANSACTIONS TESTS

    @Test
    void getAllTransactions_returnsTransactions() {
        List<Transaction> transactions =
                Collections.singletonList(mock(Transaction.class));

        when(transactionDAO.getAllTransactions())
                .thenReturn(transactions);

        List<Transaction> result =
                transactionService.getAllTransactions();

        assertEquals(1, result.size());
    }

    // GET TRANSACTIONS BY TYPE TESTS

    @Test
    void getTransactionsByType_validType_returnsTransactions() {
        when(transactionDAO.getTransactionsByType(1, "DEPOSIT"))
                .thenReturn(Collections.emptyList());

        List<Transaction> result =
                transactionService.getTransactionsByType(1, "deposit");

        assertNotNull(result);

        verify(transactionDAO).getTransactionsByType(1, "DEPOSIT");
    }

    @Test
    void getTransactionsByType_missingType_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.getTransactionsByType(1, " "));

        verifyNoInteractions(transactionDAO);
    }

    // DATE RANGE TESTS

    @Test
    void getTransactionsByDateRange_validDates_returnsTransactions() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 31, 23, 59);

        when(transactionDAO.getTransactionsByDateRange(1, start, end))
                .thenReturn(Collections.emptyList());

        List<Transaction> result =
                transactionService.getTransactionsByDateRange(1, start, end);

        assertNotNull(result);
    }

    @Test
    void getTransactionsByDateRange_nullDate_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> transactionService.getTransactionsByDateRange(
                        1, null, LocalDateTime.now()));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void getTransactionsByDateRange_invalidOrder_throwsException() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.minusDays(1);

        assertThrows(IllegalArgumentException.class, () -> transactionService.getTransactionsByDateRange(
                        1, start, end));

        verifyNoInteractions(transactionDAO);
    }

    // GET TRANSACTIONS BY TYPE AND DATE TESTS

    @Test
    void getTransactionsByTypeAndDate_validInput_returnsTransactions() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 31, 23, 59);

        when(transactionDAO.getTransactionsByTypeAndDate(
                1, "WITHDRAW", start, end))
                .thenReturn(Collections.emptyList());

        List<Transaction> result =
                transactionService.getTransactionsByTypeAndDate(
                        1, "withdraw", start, end);

        assertNotNull(result);

        verify(transactionDAO).getTransactionsByTypeAndDate(
                1, "WITHDRAW", start, end);
    }

    @Test
    void getTransactionsByTypeAndDate_missingType_throwsException() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusDays(1);

        assertThrows(IllegalArgumentException.class, () -> transactionService.getTransactionsByTypeAndDate(
                        1, " ", start, end));

        verifyNoInteractions(transactionDAO);
    }

    @Test
    void getTransactionsByTypeAndDate_invalidDates_throwsException() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.minusDays(1);

        assertThrows(IllegalArgumentException.class, () -> transactionService.getTransactionsByTypeAndDate(
                        1, "DEPOSIT", start, end));

        verifyNoInteractions(transactionDAO);
    }
}