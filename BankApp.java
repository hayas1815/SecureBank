/*
 * SecureBank - Banking System with MySQL (JDBC) demonstrating CRUD operations.
 *
 * CREATE : open an account              -> INSERT
 * READ   : view / statement / list      -> SELECT
 * UPDATE : deposit, withdraw, transfer, rename holder, change PIN, interest -> UPDATE
 * DELETE : close an account             -> DELETE
 *
 * Everything (menu, OOP model, JDBC code) is in this one file.
 * See README.md for setup and run instructions.
 */
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

/** Menu and input handling only. */
public class BankApp {
    private static final Scanner sc = new Scanner(System.in);
    private static final Bank bank = new Bank();

    public static void main(String[] args) {
        if (!connectToDatabase()) {
            return;
        }
        int choice = -1;
        do {
            printMenu();
            try {
                choice = readInt("Enter choice: ");
                switch (choice) {
                    case 1:  openAccount(); break;                  // CREATE
                    case 2:  viewAccount(); break;                  // READ
                    case 3:  statement(); break;                    // READ
                    case 4:  bank.listAccounts(); break;            // READ
                    case 5:  deposit(); break;                      // UPDATE
                    case 6:  withdraw(); break;                     // UPDATE
                    case 7:  transfer(); break;                     // UPDATE
                    case 8:  updateName(); break;                   // UPDATE
                    case 9:  changePin(); break;                    // UPDATE
                    case 10: applyInterest(); break;                // UPDATE
                    case 11: closeAccount(); break;                 // DELETE
                    case 0:  System.out.println("Thank you for using SecureBank."); break;
                    default: System.out.println("Invalid choice. Pick 0-11.");
                }
            } catch (InsufficientFundsException e) {
                System.out.println("Transaction failed: " + e.getMessage());
                System.out.println("Shortfall: Rs. " + String.format("%.0f", e.getShortfall()));
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (DatabaseException e) {
                System.out.println("Database error: " + e.getMessage());
            } catch (InputMismatchException e) {
                System.out.println("Error: please enter a valid number.");
            } finally {
                if (choice != 0) {
                    System.out.println();
                }
            }
        } while (choice != 0);
        sc.close();
    }

    /** Asks for the MySQL login, creates the database/tables if needed and tests the link. */
    private static boolean connectToDatabase() {
        String user = System.getenv("DB_USER");
        String pass = System.getenv("DB_PASS");
        if (user == null) {
            user = readLine("MySQL user [root]: ");
            if (user.isEmpty()) {
                user = "root";
            }
        }
        if (pass == null) {
            pass = readLine("MySQL password: ");
        }
        try {
            DBConnection.init(user, pass);
            System.out.println("Connected to MySQL.");
            System.out.println();
            return true;
        } catch (SQLException e) {
            System.out.println("Could not connect to MySQL: " + e.getMessage());
            System.out.println("Check that MySQL is running, the user/password are correct,");
            System.out.println("and the connector jar is in the lib folder.");
            return false;
        }
    }

    private static void printMenu() {
        System.out.println("===== SecureBank =====");
        System.out.println("CREATE : 1. Open Account");
        System.out.println("READ   : 2. View Account   3. Statement (last 5)   4. List All Accounts");
        System.out.println("UPDATE : 5. Deposit   6. Withdraw   7. Transfer");
        System.out.println("         8. Update Holder Name   9. Change PIN   10. Apply Interest");
        System.out.println("DELETE : 11. Close Account");
        System.out.println("0. Exit");
    }

    // ---------- input helpers ----------
    private static int readInt(String prompt) {
        System.out.print(prompt);
        String line = sc.nextLine().trim();
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            throw new InputMismatchException();
        }
    }

    private static double readDouble(String prompt) {
        System.out.print(prompt);
        String line = sc.nextLine().trim();
        try {
            return Double.parseDouble(line);
        } catch (NumberFormatException e) {
            throw new InputMismatchException();
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    /** Finds an account or throws a friendly error. */
    private static Account readAccount(String prompt) {
        int no = readInt(prompt);
        Account acc = bank.findAccount(no);
        if (acc == null) {
            throw new IllegalArgumentException("Account " + no + " not found.");
        }
        return acc;
    }

    /** Up to 3 PIN tries using a loop; account locks after 3 wrong attempts. */
    private static boolean authenticate(Account acc) {
        if (acc.isLocked()) {
            System.out.println("Account " + acc.getAccountNumber() + " is LOCKED. Contact the bank.");
            return false;
        }
        while (!acc.isLocked()) {
            String pin = readLine("Enter PIN: ");
            boolean ok = acc.verifyPin(pin);
            bank.saveSecurity(acc);          // failed attempts / lock status survive restarts
            if (ok) {
                return true;
            }
            if (acc.isLocked()) {
                System.out.println("Too many wrong attempts. Account has been LOCKED.");
            } else {
                System.out.println("Wrong PIN. Attempts left: " + acc.attemptsLeft());
            }
        }
        return false;
    }

    // ---------- CREATE ----------
    private static void openAccount() {
        int type = readInt("Account type (1 = Savings, 2 = Current): ");
        if (type != 1 && type != 2) {
            throw new IllegalArgumentException("Account type must be 1 or 2.");
        }
        String name = readLine("Holder name: ");
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        String pin = readLine("Set 4-digit PIN: ");
        if (!pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits.");
        }
        double opening = readDouble("Opening balance: Rs. ");
        if (opening < 0) {
            throw new IllegalArgumentException("Opening balance cannot be negative.");
        }
        Account acc = bank.openAccount(type == 1, name, pin, opening);
        System.out.println("Account created successfully!");
        acc.displayDetails();
    }

    // ---------- READ ----------
    private static void viewAccount() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        acc.displayDetails();
    }

    private static void statement() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        acc.displayDetails();
        acc.showLastTransactions();
    }

    // ---------- UPDATE ----------
    private static void deposit() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        double amt = readDouble("Amount: ");
        bank.deposit(acc, amt);
        System.out.println("Deposited. New balance: Rs. " + String.format("%.2f", acc.getBalance()));
    }

    private static void withdraw() throws InsufficientFundsException {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        double amt = readDouble("Amount: ");
        bank.withdraw(acc, amt);
        if (acc instanceof CurrentAccount && ((CurrentAccount) acc).isUsingOverdraft()) {
            System.out.print("Withdrawn using overdraft. ");
        } else {
            System.out.print("Withdrawn. ");
        }
        System.out.println("New balance: Rs. " + String.format("%.2f", acc.getBalance()));
    }

    private static void transfer() throws InsufficientFundsException {
        Account from = readAccount("From Account No: ");
        if (!authenticate(from)) return;
        Account to = readAccount("To Account No: ");
        double amt = readDouble("Amount: ");
        bank.transfer(from, to, amt);
        System.out.println("Transferred Rs. " + String.format("%.2f", amt)
                + " to A/C " + to.getAccountNumber() + ".");
        System.out.println("Your new balance: Rs. " + String.format("%.2f", from.getBalance()));
    }

    private static void updateName() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        String name = readLine("New holder name: ");
        bank.updateHolderName(acc, name);
        System.out.println("Holder name updated to: " + name);
    }

    private static void changePin() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        String newPin = readLine("New 4-digit PIN: ");
        bank.changePin(acc, newPin);
        System.out.println("PIN changed successfully.");
    }

    private static void applyInterest() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        if (acc instanceof SavingsAccount) {
            double interest = bank.applyInterest((SavingsAccount) acc);
            System.out.println("Interest of Rs. " + String.format("%.2f", interest)
                    + " credited. New balance: Rs. " + String.format("%.2f", acc.getBalance()));
        } else {
            System.out.println("Interest applies to Savings accounts only.");
        }
    }

    // ---------- DELETE ----------
    private static void closeAccount() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        String sure = readLine("Close account " + acc.getAccountNumber()
                + " permanently? Type YES to confirm: ");
        if (!sure.equals("YES")) {
            System.out.println("Cancelled. Account was not closed.");
            return;
        }
        double payout = bank.closeAccount(acc);
        System.out.println("Account " + acc.getAccountNumber() + " closed. Rs. "
                + String.format("%.2f", payout) + " paid out.");
    }
}


/** Custom checked exception carrying a helpful message and the shortfall amount. */
class InsufficientFundsException extends Exception {
    private final double shortfall;

    public InsufficientFundsException(String message, double shortfall) {
        super(message);
        this.shortfall = shortfall;
    }

    public double getShortfall() {
        return shortfall;
    }
}

/** Unchecked wrapper so SQL problems do not clutter every method signature. */
class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}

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

class SavingsAccount extends Account {
    public static final double MIN_BALANCE = 1000.0;          // final: cannot change
    public static final double INTEREST_RATE = 0.04;          // 4% yearly

    public SavingsAccount(int accountNumber, String holderName, String pin, double openingBalance) {
        super(accountNumber, holderName, pin, openingBalance);   // constructor chaining
        if (openingBalance < MIN_BALANCE) {
            throw new IllegalArgumentException(
                    "Savings account needs an opening balance of at least Rs. " + format(MIN_BALANCE));
        }
    }

    /** Constructor used when loading from the database (no opening-balance check). */
    public SavingsAccount(int accountNumber, String holderName, String pinHash, double balance,
                          int failedAttempts, boolean locked, String[] history) {
        super(accountNumber, holderName, pinHash, balance, failedAttempts, locked, history);
    }

    @Override
    public String getType() { return "Savings"; }

    /** Savings cannot drop below the minimum balance. */
    @Override
    public void withdraw(double amount) throws InsufficientFundsException {
        validateAmount(amount);
        double remaining = getBalance() - amount;
        if (remaining < MIN_BALANCE) {
            throw new InsufficientFundsException(
                    "Savings account must keep Rs. " + format(MIN_BALANCE).replace(".00", "") + " minimum.",
                    MIN_BALANCE - remaining);
        }
        debit(amount);
    }

    /** FR-7: only SavingsAccount has this method. */
    public double applyInterest() {
        double interest = Math.round(getBalance() * INTEREST_RATE * 100) / 100.0;
        deposit(interest);
        return interest;
    }

    @Override
    public void displayDetails() {
        super.displayDetails();
        System.out.println("Min Balance: Rs. " + format(MIN_BALANCE));
        System.out.println("Interest   : " + (INTEREST_RATE * 100) + "% per year");
    }
}

class CurrentAccount extends Account {
    public static final double OVERDRAFT_LIMIT = 5000.0;      // final: cannot change

    public CurrentAccount(int accountNumber, String holderName, String pin, double openingBalance) {
        super(accountNumber, holderName, pin, openingBalance);
    }

    /** Constructor used when loading from the database. */
    public CurrentAccount(int accountNumber, String holderName, String pinHash, double balance,
                          int failedAttempts, boolean locked, String[] history) {
        super(accountNumber, holderName, pinHash, balance, failedAttempts, locked, history);
    }

    @Override
    public String getType() { return "Current"; }

    /** Current accounts may go negative, up to the overdraft limit. */
    @Override
    public void withdraw(double amount) throws InsufficientFundsException {
        validateAmount(amount);
        double remaining = getBalance() - amount;
        if (remaining < -OVERDRAFT_LIMIT) {
            throw new InsufficientFundsException(
                    "Overdraft limit of Rs. " + format(OVERDRAFT_LIMIT).replace(".00", "") + " exceeded.",
                    -OVERDRAFT_LIMIT - remaining);
        }
        debit(amount);
    }

    public boolean isUsingOverdraft() {
        return getBalance() < 0;
    }

    @Override
    public void displayDetails() {
        super.displayDetails();
        System.out.println("Overdraft  : up to Rs. " + format(OVERDRAFT_LIMIT));
    }
}

/** Creates JDBC connections and makes sure the database and tables exist. */
class DBConnection {
    // Change HOST/PORT here if your MySQL does not run on the default address.
    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String DB_NAME = "securebank";
    private static final String OPTIONS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static String user;
    private static String password;

    private DBConnection() { }

    /** Stores the login, creates the database and tables if missing, and tests the connection. */
    public static void init(String dbUser, String dbPassword) throws SQLException {
        user = dbUser;
        password = dbPassword;

        // 1) connect to the server only, so we can create the database if needed
        try (Connection c = DriverManager.getConnection(
                "jdbc:mysql://" + HOST + ":" + PORT + "/" + OPTIONS, user, password);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
        }

        // 2) connect to the database and create the tables if needed
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS accounts ("
              + " account_no INT PRIMARY KEY,"
              + " account_type ENUM('SAVINGS','CURRENT') NOT NULL,"
              + " holder_name VARCHAR(100) NOT NULL,"
              + " pin_hash CHAR(64) NOT NULL,"
              + " balance DECIMAL(12,2) NOT NULL,"
              + " failed_attempts INT NOT NULL DEFAULT 0,"
              + " is_locked BOOLEAN NOT NULL DEFAULT FALSE,"
              + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS transactions ("
              + " txn_id BIGINT AUTO_INCREMENT PRIMARY KEY,"
              + " account_no INT NOT NULL,"
              + " description VARCHAR(150) NOT NULL,"
              + " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
              + " CONSTRAINT fk_txn_account FOREIGN KEY (account_no) REFERENCES accounts(account_no))");
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME + OPTIONS, user, password);
    }
}

/** All SQL lives here (Data Access Object). Every statement is a PreparedStatement. */
class AccountDAO {

    /** Savings numbers start at 1001, Current numbers at 2001. */
    public int nextAccountNumber(boolean savings) {
        String sql = "SELECT COALESCE(MAX(account_no), ?) + 1 FROM accounts WHERE account_type = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, savings ? 1000 : 2000);
            ps.setString(2, savings ? "SAVINGS" : "CURRENT");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not generate account number: " + e.getMessage(), e);
        }
    }

    /** Inserts the account and its opening transaction together (one JDBC transaction). */
    public void insert(Account a) {
        Connection c = null;
        try {
            c = DBConnection.getConnection();
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO accounts (account_no, account_type, holder_name, pin_hash, balance,"
                  + " failed_attempts, is_locked) VALUES (?,?,?,?,?,?,?)")) {
                ps.setInt(1, a.getAccountNumber());
                ps.setString(2, a.getType().toUpperCase());
                ps.setString(3, a.getHolderName());
                ps.setString(4, a.getPinHash());
                ps.setDouble(5, a.getBalance());
                ps.setInt(6, a.getFailedAttempts());
                ps.setBoolean(7, a.isLocked());
                ps.executeUpdate();
            }
            insertTxn(c, a.getAccountNumber(), a.getLastTransaction());
            c.commit();
        } catch (SQLException e) {
            rollbackQuietly(c);
            throw new DatabaseException("Could not save account: " + e.getMessage(), e);
        } finally {
            closeQuietly(c);
        }
    }

    /** Returns a fresh Account object built from the database row, or null if not found. */
    public Account find(int accountNo) {
        String sql = "SELECT account_type, holder_name, pin_hash, balance, failed_attempts, is_locked"
                   + " FROM accounts WHERE account_no = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, accountNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String type = rs.getString("account_type");
                String name = rs.getString("holder_name");
                String hash = rs.getString("pin_hash");
                double balance = rs.getDouble("balance");
                int failed = rs.getInt("failed_attempts");
                boolean locked = rs.getBoolean("is_locked");
                String[] last = lastFive(c, accountNo);
                if (type.equals("SAVINGS")) {
                    return new SavingsAccount(accountNo, name, hash, balance, failed, locked, last);
                }
                return new CurrentAccount(accountNo, name, hash, balance, failed, locked, last);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not read account: " + e.getMessage(), e);
        }
    }

    /** Last 5 transactions, oldest first, ready to fill the fixed-size array in Account. */
    private String[] lastFive(Connection c, int accountNo) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT description FROM transactions WHERE account_no = ?"
              + " ORDER BY txn_id DESC LIMIT 5")) {
            ps.setInt(1, accountNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(0, rs.getString(1));    // insert at front -> oldest first
                }
            }
        }
        return rows.toArray(new String[0]);
    }

    public List<String> listSummaries() {
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT account_no, holder_name, account_type FROM accounts ORDER BY account_no");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String type = rs.getString(3);
                out.add(rs.getInt(1) + " - " + rs.getString(2) + " ("
                        + type.charAt(0) + type.substring(1).toLowerCase() + ")");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not list accounts: " + e.getMessage(), e);
        }
        return out;
    }

    /** Saves the new balance and the latest transaction line together. */
    public void saveBalance(Account a) {
        Connection c = null;
        try {
            c = DBConnection.getConnection();
            c.setAutoCommit(false);
            updateBalance(c, a);
            insertTxn(c, a.getAccountNumber(), a.getLastTransaction());
            c.commit();
        } catch (SQLException e) {
            rollbackQuietly(c);
            throw new DatabaseException("Could not save transaction: " + e.getMessage(), e);
        } finally {
            closeQuietly(c);
        }
    }

    /**
     * Saves both sides of a transfer in ONE JDBC transaction.
     * If any statement fails, rollback() undoes everything: money is never lost or created.
     */
    public void saveTransfer(Account from, Account to, double amount) {
        Connection c = null;
        try {
            c = DBConnection.getConnection();
            c.setAutoCommit(false);
            updateBalance(c, from);
            updateBalance(c, to);
            insertTxn(c, from.getAccountNumber(), "Transfer to A/C " + to.getAccountNumber()
                    + " -Rs. " + String.format("%.2f", amount)
                    + "  | Balance: Rs. " + String.format("%.2f", from.getBalance()));
            insertTxn(c, to.getAccountNumber(), "Transfer from A/C " + from.getAccountNumber()
                    + " +Rs. " + String.format("%.2f", amount)
                    + "  | Balance: Rs. " + String.format("%.2f", to.getBalance()));
            c.commit();
        } catch (SQLException e) {
            rollbackQuietly(c);
            throw new DatabaseException("Transfer failed and was rolled back: " + e.getMessage(), e);
        } finally {
            closeQuietly(c);
        }
    }

    /** Saves PIN failure count and lock status. */
    public void saveSecurity(Account a) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE accounts SET failed_attempts = ?, is_locked = ? WHERE account_no = ?")) {
            ps.setInt(1, a.getFailedAttempts());
            ps.setBoolean(2, a.isLocked());
            ps.setInt(3, a.getAccountNumber());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not save PIN status: " + e.getMessage(), e);
        }
    }

    /** UPDATE: changes the holder name. */
    public void updateHolderName(int accountNo, String newName) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE accounts SET holder_name = ? WHERE account_no = ?")) {
            ps.setString(1, newName);
            ps.setInt(2, accountNo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not update name: " + e.getMessage(), e);
        }
    }

    /** UPDATE: stores the hash of a new PIN and clears old failed attempts. */
    public void updatePinHash(int accountNo, String newPinHash) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE accounts SET pin_hash = ?, failed_attempts = 0 WHERE account_no = ?")) {
            ps.setString(1, newPinHash);
            ps.setInt(2, accountNo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not change PIN: " + e.getMessage(), e);
        }
    }

    /**
     * DELETE: removes the account and its transactions in ONE JDBC transaction.
     * Transactions go first because of the foreign key.
     */
    public void delete(int accountNo) {
        Connection c = null;
        try {
            c = DBConnection.getConnection();
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM transactions WHERE account_no = ?")) {
                ps.setInt(1, accountNo);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM accounts WHERE account_no = ?")) {
                ps.setInt(1, accountNo);
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            rollbackQuietly(c);
            throw new DatabaseException("Could not close account: " + e.getMessage(), e);
        } finally {
            closeQuietly(c);
        }
    }

    // ---------- helpers ----------
    private void updateBalance(Connection c, Account a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE accounts SET balance = ? WHERE account_no = ?")) {
            ps.setDouble(1, a.getBalance());
            ps.setInt(2, a.getAccountNumber());
            ps.executeUpdate();
        }
    }

    private void insertTxn(Connection c, int accountNo, String description) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO transactions (account_no, description) VALUES (?, ?)")) {
            ps.setInt(1, accountNo);
            ps.setString(2, description);
            ps.executeUpdate();
        }
    }

    private void rollbackQuietly(Connection c) {
        if (c != null) {
            try { c.rollback(); } catch (SQLException ignored) { }
        }
    }

    private void closeQuietly(Connection c) {
        if (c != null) {
            try { c.close(); } catch (SQLException ignored) { }
        }
    }
}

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

    public void listAccounts() {
        List<String> rows = dao.listSummaries();
        if (rows.isEmpty()) {
            System.out.println("No accounts yet.");
            return;
        }
        for (String r : rows) {
            System.out.println(r);
        }
    }
}
