package DAO;

import Models.BankAccount;
import java.util.List;

public interface BankAccountDAO {

    public void createAccount(BankAccount account);

    public BankAccount getAccountById(int accountId);

    public List<BankAccount> getAccountsByCustomerId(int customerId);

    public List<BankAccount> getAllAccounts();

    public void updateAccount(BankAccount account);

    public void closeAccount(int accountId);

    public void freezeAccount(int accountId);

    public void unfreezeAccount(int accountId);
}
