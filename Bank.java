import java.util.ArrayList;

/** Stores accounts, looks them up by number and performs transfers. */
public class Bank {
    private final ArrayList<Account> accounts = new ArrayList<>();
    private int nextSavingsNo = 1001;
    private int nextCurrentNo = 2001;

    /** FR-1: returns the new account (held as the parent type - polymorphism). */
    public Account openAccount(boolean savings, String name, String pin, double openingBalance) {
        Account acc;
        if (savings) {
            acc = new SavingsAccount(nextSavingsNo, name, pin, openingBalance);
            nextSavingsNo++;
        } else {
            acc = new CurrentAccount(nextCurrentNo, name, pin, openingBalance);
            nextCurrentNo++;
        }
        accounts.add(acc);
        return acc;
    }

    public Account findAccount(int number) {
        for (Account a : accounts) {
            if (a.getAccountNumber() == number) {
                return a;
            }
        }
        return null;
    }

    /** FR-5: if the withdrawal fails, the exception propagates and nothing is deposited. */
    public void transfer(Account from, Account to, double amount) throws InsufficientFundsException {
        if (from == to) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }
        from.withdraw(amount);       // polymorphic call: applies the right rules
        to.deposit(amount);
    }

    public void listAccounts() {
        if (accounts.isEmpty()) {
            System.out.println("No accounts yet.");
            return;
        }
        for (Account a : accounts) {
            System.out.println(a.getAccountNumber() + " - " + a.getHolderName() + " (" + a.getType() + ")");
        }
    }
}
