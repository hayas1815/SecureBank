import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Parent class for all accounts. Cannot be instantiated directly - use a child type. */
abstract class Account {
    private static final int MAX_PIN_ATTEMPTS = 3;
    private static final int HISTORY_SIZE = 5;

    private final int accountNumber;
    private final String holderName;
    private final String pinHash;           // only the hash of the PIN is kept
    private double balance;                 // private: changed only through methods

    private int failedAttempts;
    private boolean locked;

    // Fixed-size array holding the last 5 transactions (circular buffer)
    private final String[] history = new String[HISTORY_SIZE];
    private int historyCount = 0;           // total transactions recorded in memory

    /** Constructor for a brand-new account. */
    protected Account(int accountNumber, String holderName, String pin, double openingBalance) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.pinHash = hash(pin);
        this.balance = openingBalance;
        this.failedAttempts = 0;
        this.locked = false;
        recordTransaction("Account opened with Rs. " + format(openingBalance));
    }

    /** Constructor used when an account is loaded back from the database. */
    protected Account(int accountNumber, String holderName, String pinHash, double balance,
                      int failedAttempts, boolean locked, String[] lastTransactionsOldestFirst) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.pinHash = pinHash;
        this.balance = balance;
        this.failedAttempts = failedAttempts;
        this.locked = locked;
        for (String t : lastTransactionsOldestFirst) {
            recordTransaction(t);
        }
    }

    // ---------- getters ----------
    public int getAccountNumber() { return accountNumber; }
    public String getHolderName() { return holderName; }
    public double getBalance()    { return balance; }
    public boolean isLocked()     { return locked; }
    public int getFailedAttempts(){ return failedAttempts; }
    public String getPinHash()    { return pinHash; }
    public abstract String getType();

    // ---------- PIN handling ----------
    public static String hash(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(pin.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /** Returns true if PIN matches. Locks the account after 3 consecutive wrong attempts. */
    public boolean verifyPin(String entered) {
        if (locked) {
            return false;
        }
        if (pinHash.equals(hash(entered))) {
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
    /** Amount must be positive. */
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
            throw new InsufficientFundsException("Insufficient balance.", amount - balance);
        }
        debit(amount);
    }

    protected void validateAmount(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }
    }

    protected void debit(double amount) {
        balance -= amount;
        recordTransaction("Withdrawal -Rs. " + format(amount) + "  | Balance: Rs. " + format(balance));
    }

    // ---------- statement ----------
    private void recordTransaction(String text) {
        history[historyCount % HISTORY_SIZE] = text;
        historyCount++;
    }

    /** The most recent transaction text - the Bank saves this to the database. */
    public String getLastTransaction() {
        return history[(historyCount - 1) % HISTORY_SIZE];
    }

    /** The last (up to) 5 transactions, oldest first, read from the fixed-size array. */
    public String[] getLastTransactions() {
        int shown = Math.min(historyCount, HISTORY_SIZE);
        int start = historyCount - shown;
        String[] out = new String[shown];
        for (int i = 0; i < shown; i++) {
            out[i] = history[(start + i) % HISTORY_SIZE];
        }
        return out;
    }

    public String getStatus() {
        return locked ? "LOCKED" : "Active";
    }

    /** Re-opens a locked account (admin action). */
    public void unlock() {
        locked = false;
        failedAttempts = 0;
    }

    protected static String format(double value) {
        return String.format("%.2f", value);
    }
}
