import java.util.List;

/**
 * Business operations. The account rules (min balance, overdraft) still run in the
 * Account classes through polymorphism; this class only loads and saves via the DAO.
 */
class Bank {
    private final AccountDAO dao = new AccountDAO();

    /** Returns the new account (held as the parent type - polymorphism). */
    public Account openAccount(boolean savings, String name, String pin, double openingBalance) {
        int number = dao.nextAccountNumber(savings);
        Account acc;
        if (savings) {
            acc = new SavingsAccount(number, name, pin, openingBalance);
        } else {
            acc = new CurrentAccount(number, name, pin, openingBalance);
        }
        dao.insert(acc);
        return acc;
    }

    /** Always reads a fresh copy from the database. Returns null if not found. */
    public Account findAccount(int number) {
        return dao.find(number);
    }

    public void deposit(Account acc, double amount) {
        acc.deposit(amount);
        dao.saveBalance(acc);
    }

    public void withdraw(Account acc, double amount) throws InsufficientFundsException {
        acc.withdraw(amount);          // rules checked here; throws before any change is saved
        dao.saveBalance(acc);
    }

    public double applyInterest(SavingsAccount acc) {
        double interest = acc.applyInterest();
        dao.saveBalance(acc);
        return interest;
    }

    public void transfer(Account from, Account to, double amount) throws InsufficientFundsException {
        if (from.getAccountNumber() == to.getAccountNumber()) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }
        from.withdraw(amount);         // polymorphic call: applies the right rules
        to.deposit(amount);
        dao.saveTransfer(from, to, amount);
    }

    public void updateHolderName(Account acc, String newName) {
        if (newName.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        dao.updateHolderName(acc.getAccountNumber(), newName);
    }

    public void changePin(Account acc, String newPin) {
        if (!newPin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits.");
        }
        dao.updatePinHash(acc.getAccountNumber(), Account.hash(newPin));
    }

    /** DELETE: pays out the remaining balance and removes the account. Returns the payout. */
    public double closeAccount(Account acc) {
        if (acc.getBalance() < 0) {
            throw new IllegalArgumentException("Clear the overdraft of Rs. "
                    + String.format("%.2f", -acc.getBalance()) + " before closing this account.");
        }
        double payout = acc.getBalance();
        dao.delete(acc.getAccountNumber());
        return payout;
    }

    /** Persists failed-attempt count and lock status after a PIN check. */
    public void saveSecurity(Account acc) {
        dao.saveSecurity(acc);
    }

    public List<Object[]> accountRows() { return dao.listRows(); }

    public List<Object[]> transactionRows(int accountNo) { return dao.transactionRows(accountNo); }

    public void unlock(Account acc) {
        acc.unlock();
        dao.unlock(acc.getAccountNumber());
    }

    public boolean login(String username, String password) {
        return dao.checkAdmin(username, password);
    }

    public int nextNumber(boolean savings) { return dao.nextAccountNumber(savings); }
}
