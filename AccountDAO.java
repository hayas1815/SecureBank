import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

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

    // ---------- READ: data for the GUI tables ----------

    /** READ: one row per account for the View screen. Columns: no, holder, type, balance, status. */
    public List<Object[]> listRows() {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT account_no, holder_name, account_type, balance, is_locked"
               + " FROM accounts ORDER BY account_no");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String type = rs.getString(3);
                out.add(new Object[] {
                    rs.getInt(1), rs.getString(2),
                    type.charAt(0) + type.substring(1).toLowerCase(),
                    String.format("%.2f", rs.getDouble(4)),
                    rs.getBoolean(5) ? "LOCKED" : "Active" });
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not list accounts: " + e.getMessage(), e);
        }
        return out;
    }

    /** READ: full transaction history of one account, newest first. Columns: id, description, time. */
    public List<Object[]> transactionRows(int accountNo) {
        List<Object[]> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT txn_id, description, created_at FROM transactions"
               + " WHERE account_no = ? ORDER BY txn_id DESC")) {
            ps.setInt(1, accountNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new Object[] { rs.getLong(1), rs.getString(2), rs.getTimestamp(3).toString() });
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not read transactions: " + e.getMessage(), e);
        }
        return out;
    }

    /** UPDATE: admin re-opens a locked account. */
    public void unlock(int accountNo) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE accounts SET is_locked = FALSE, failed_attempts = 0 WHERE account_no = ?")) {
            ps.setInt(1, accountNo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not unlock account: " + e.getMessage(), e);
        }
    }

    /** Admin login check. PreparedStatement means the typed text can never change the SQL (no SQL injection). */
    public boolean checkAdmin(String username, String password) {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT 1 FROM admin_users WHERE username = ? AND password_hash = ?")) {
            ps.setString(1, username);
            ps.setString(2, Account.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Login check failed: " + e.getMessage(), e);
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
