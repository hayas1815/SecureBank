/** Parent class for all accounts. Cannot be instantiated directly - use a child type. */
public abstract class Account {
    private static final int MAX_PIN_ATTEMPTS = 3;
    private static final int HISTORY_SIZE = 5;

    private final int accountNumber;
    private final String holderName;
    private final String pin;
    private double balance;                 // private: changed only through methods

    private int failedAttempts = 0;
    private boolean locked = false;

    // Fixed-size array holding the last 5 transactions (circular buffer)
    private final String[] history = new String[HISTORY_SIZE];
    private int historyCount = 0;           // total transactions ever recorded

    protected Account(int accountNumber, String holderName, String pin, double openingBalance) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.pin = pin;
        this.balance = openingBalance;
        recordTransaction("Account opened with Rs. " + format(openingBalance));
    }

    // ---------- getters ----------
    public int getAccountNumber() { return accountNumber; }
    public String getHolderName() { return holderName; }
    public double getBalance()    { return balance; }
    public boolean isLocked()     { return locked; }
    public abstract String getType();

    // ---------- PIN handling (FR-6) ----------
    /** Returns true if PIN matches. Locks the account after 3 consecutive wrong attempts. */
    public boolean verifyPin(String entered) {
        if (locked) {
            return false;
        }
        if (pin.equals(entered)) {
            failedAttempts = 0;
            return true;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_PIN_ATTEMPTS) {
            locked = true;
        }
        return false;
    }

    public int attemptsLeft() {
        return MAX_PIN_ATTEMPTS - failedAttempts;
    }

    // ---------- transactions ----------
    /** FR-2: amount must be positive. */
    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive.");
        }
        balance += amount;
        recordTransaction("Deposit    +Rs. " + format(amount) + "  | Balance: Rs. " + format(balance));
    }

    /** Base rule: balance may not go below zero. Children override with their own rules. */
    public void withdraw(double amount) throws InsufficientFundsException {
        validateAmount(amount);
        if (amount > balance) {
            throw new InsufficientFundsException(
                    "Insufficient balance.", amount - balance);
        }
        debit(amount);
    }

    /** Shared helper so children can reuse the amount check. */
    protected void validateAmount(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }
    }

    /** The only place (besides deposit) that changes the private balance on a withdrawal. */
    protected void debit(double amount) {
        balance -= amount;
        recordTransaction("Withdrawal -Rs. " + format(amount) + "  | Balance: Rs. " + format(balance));
    }

    // ---------- statement (FR-8) ----------
    private void recordTransaction(String text) {
        history[historyCount % HISTORY_SIZE] = text;
        historyCount++;
    }

    public void showLastTransactions() {
        System.out.println("--- Last transactions for A/C " + accountNumber + " ---");
        int shown = Math.min(historyCount, HISTORY_SIZE);
        int start = historyCount - shown;
        for (int i = 0; i < shown; i++) {
            System.out.println((i + 1) + ". " + history[(start + i) % HISTORY_SIZE]);
        }
    }

    // ---------- display ----------
    public void displayDetails() {
        System.out.println("Account No : " + accountNumber);
        System.out.println("Holder     : " + holderName);
        System.out.println("Type       : " + getType());
        System.out.println("Balance    : Rs. " + format(balance));
        System.out.println("Status     : " + (locked ? "LOCKED" : "Active"));
    }

    protected static String format(double value) {
        return String.format("%.2f", value);
    }
}
