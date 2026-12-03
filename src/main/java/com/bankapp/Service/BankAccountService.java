package Service;

import DAO.BankAccountDAO;
import Models.BankAccount;
import java.util.List;

/**
 * Service layer for managing bank accounts, balance rules, and account lifecycle states
 * (active, frozen, and closed) backed by {BankAccountDAO}.
 */
public class BankAccountService {

    private BankAccountDAO bankAccountDAO;

    /**
     * Creates a {BankAccountService} backed by the given DAO.
     *
     * @param bankAccountDAO data access object used to persist and retrieve bank accounts
     */
    public BankAccountService(BankAccountDAO bankAccountDAO) {
        this.bankAccountDAO = bankAccountDAO;
    }

    /**
     * Validates and creates a new bank account.
     * New accounts must reference a valid customer, use {CHECKING} or {SAVINGS},
     * start with a non-negative balance, and have {ACTIVE} status.
     *
     * @param account bank account entity to create
     * @throws IllegalArgumentException if any field or business rule check fails
     */
    public void createAccount(BankAccount account) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null");
        }
        if (account.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        if (account.getAccountType() == null || (!account.getAccountType().equalsIgnoreCase("CHECKING") &&
                        !account.getAccountType().equalsIgnoreCase("SAVINGS"))) {
            throw new IllegalArgumentException("Invalid account type");
        }
        if (account.getBalance() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        if (account.getStatus() == null || !account.getStatus().equalsIgnoreCase("ACTIVE")) {
            throw new IllegalArgumentException(
                    "New accounts must have ACTIVE status"
            );
        }
        bankAccountDAO.createAccount(account);
    }

    /**
     * Retrieves a bank account by ID.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @return matching {BankAccount}
     * @throws IllegalArgumentException if {accountId} is invalid or no account is found
     */
    public BankAccount getAccountById(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        BankAccount account = bankAccountDAO.getAccountById(accountId);

        if (account == null) {
            throw new IllegalArgumentException("Account not found");
        }
        return account;
    }

    /**
     * Retrieves all bank accounts belonging to a customer.
     *
     * @param customerId target customer identifier (must be greater than 0)
     * @return list of {BankAccount} records for the customer
     * @throws IllegalArgumentException if {customerId} is less than or equal to 0
     */
    public List<BankAccount> getAccountsByCustomerId(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        return bankAccountDAO.getAccountsByCustomerId(customerId);
    }

    /**
     * Retrieves all bank accounts in the system.
     *
     * @return list of all {BankAccount} records
     */
    public List<BankAccount> getAllAccounts() {
        return bankAccountDAO.getAllAccounts();
    }

    /**
     * Validates and updates an existing bank account.
     *
     * @param account updated bank account entity with a valid ID and non-negative balance
     * @throws IllegalArgumentException if {account} is null, has an invalid ID, or has a negative balance
     */
    public void updateAccount(BankAccount account) {
        if (account == null || account.getAccountId() <= 0) {
            throw new IllegalArgumentException("Invalid account");
        }
        if (account.getBalance() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        bankAccountDAO.updateAccount(account);
    }

    /**
     * Closes an account if it is currently {ACTIVE} and has a zero balance.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @throws IllegalArgumentException if the account does not exist, is not active, or still holds funds
     */
    public void closeAccount(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        BankAccount account = getAccountById(accountId);

        if (!account.getStatus().equalsIgnoreCase("ACTIVE")) {
            throw new IllegalArgumentException(
                    "Only active accounts can be closed"
            );
        }
        if (account.getBalance() != 0) {
            throw new IllegalArgumentException(
                    "Account balance must be zero before closing"
            );
        }
        bankAccountDAO.closeAccount(accountId);
    }

    /**
     * Freezes an {ACTIVE} bank account to block transactions until unfrozen.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @throws IllegalArgumentException if the account does not exist or is not currently {ACTIVE}
     */
    public void freezeAccount(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        BankAccount account = getAccountById(accountId);

        if (!account.getStatus().equalsIgnoreCase("ACTIVE")) {
            throw new IllegalArgumentException(
                    "Only active accounts can be frozen"
            );
        }
        bankAccountDAO.freezeAccount(accountId);
    }

    /**
     * Unfreezes a {FROZEN} bank account, restoring it to active use.
     *
     * @param accountId bank account identifier (must be greater than 0)
     * @throws IllegalArgumentException if the account does not exist or is not currently {FROZEN}
     */
    public void unfreezeAccount(int accountId) {
        if (accountId <= 0) {
            throw new IllegalArgumentException("Invalid account ID");
        }
        BankAccount account = getAccountById(accountId);

        if (!account.getStatus().equalsIgnoreCase("FROZEN")) {
            throw new IllegalArgumentException(
                    "Only frozen accounts can be unfrozen"
            );
        }
        bankAccountDAO.unfreezeAccount(accountId);
    }
}