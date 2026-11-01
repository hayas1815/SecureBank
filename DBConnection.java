import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/** Creates JDBC connections and makes sure the database and tables exist (the "conn" class). */
class DBConnection {
    private static String host = "localhost";
    private static String port = "3306";
    private static final String DB_NAME = "securebank";
    private static final String OPTIONS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static String user = "root";
    private static String password = "";

    private DBConnection() { }

    /** Reads optional db.properties (host, port, user, password) from the project folder. */
    public static void loadConfig() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (IOException e) {
            return;                                   // no file: use the defaults / the login dialog
        }
        host = p.getProperty("host", host).trim();
        port = p.getProperty("port", port).trim();
        user = p.getProperty("user", user).trim();
        password = p.getProperty("password", password);
    }

    public static String getUser() { return user; }
    public static String getPassword() { return password; }

    public static void setLogin(String dbUser, String dbPassword) {
        user = dbUser;
        password = dbPassword;
    }

    /** Creates the database and tables if missing, and the default admin. Throws if MySQL cannot be reached. */
    public static void init() throws SQLException {
        // 1) connect to the server only, so the database can be created if needed
        try (Connection c = DriverManager.getConnection(
                "jdbc:mysql://" + host + ":" + port + "/" + OPTIONS, user, password);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
        }

        // 2) connect to the database and create the tables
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
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS admin_users ("
              + " username VARCHAR(50) PRIMARY KEY,"
              + " password_hash CHAR(64) NOT NULL)");

            // default admin: admin / admin123 (stored only as a SHA-256 hash)
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT IGNORE INTO admin_users (username, password_hash) VALUES (?, ?)")) {
                ps.setString(1, "admin");
                ps.setString(2, Account.hash("admin123"));
                ps.executeUpdate();
            }
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                "jdbc:mysql://" + host + ":" + port + "/" + DB_NAME + OPTIONS, user, password);
    }
}
