package Service;

import DAO.BankAccountDAO;
import Models.BankAccount;
import java.util.List;

public class BankAccountService {

    private BankAccountDAO bankAccountDAO;

    public BankAccountService(BankAccountDAO bankAccountDAO) {
        this.bankAccountDAO = bankAccountDAO;
    }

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

    public List<BankAccount> getAccountsByCustomerId(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID");
        }
        return bankAccountDAO.getAccountsByCustomerId(customerId);
    }

    public List<BankAccount> getAllAccounts() {
        return bankAccountDAO.getAllAccounts();
    }

    public void updateAccount(BankAccount account) {
        if (account == null || account.getAccountId() <= 0) {
            throw new IllegalArgumentException("Invalid account");
        }
        if (account.getBalance() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        bankAccountDAO.updateAccount(account);
    }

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