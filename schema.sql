-- SecureBank database schema (MySQL 8+). The application also creates these automatically on start.
CREATE DATABASE IF NOT EXISTS securebank;
USE securebank;

CREATE TABLE IF NOT EXISTS accounts (
    account_no      INT           PRIMARY KEY,
    account_type    ENUM('SAVINGS','CURRENT') NOT NULL,
    holder_name     VARCHAR(100)  NOT NULL,
    pin_hash        CHAR(64)      NOT NULL,          -- SHA-256 of the PIN, never the PIN itself
    balance         DECIMAL(12,2) NOT NULL,
    failed_attempts INT           NOT NULL DEFAULT 0,
    is_locked       BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS transactions (
    txn_id       BIGINT        AUTO_INCREMENT PRIMARY KEY,
    account_no   INT           NOT NULL,
    description  VARCHAR(150)  NOT NULL,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_txn_account FOREIGN KEY (account_no) REFERENCES accounts(account_no)
);

CREATE TABLE IF NOT EXISTS admin_users (
    username       VARCHAR(50) PRIMARY KEY,
    password_hash  CHAR(64)    NOT NULL              -- SHA-256 of the password
);

-- Default admin created by the application on first run: admin / admin123
-- (the application inserts the SHA-256 hash of "admin123"; shown here for reference)
-- INSERT IGNORE INTO admin_users VALUES ('admin', SHA2('admin123', 256));

-- ---------------------------------------------------------------------------
-- The SQL behind each CRUD operation (all are PreparedStatements in the Java code)
-- LOGIN  : SELECT 1 FROM admin_users WHERE username = ? AND password_hash = ?;
-- CREATE : INSERT INTO accounts (...) VALUES (...);
--          INSERT INTO transactions (account_no, description) VALUES (?, ?);
-- READ   : SELECT ... FROM accounts ORDER BY account_no;
--          SELECT ... FROM accounts WHERE account_no = ?;
--          SELECT description FROM transactions WHERE account_no = ? ORDER BY txn_id DESC LIMIT 5;
-- UPDATE : UPDATE accounts SET balance = ? WHERE account_no = ?;            -- deposit / withdraw / transfer / interest
--          UPDATE accounts SET holder_name = ? WHERE account_no = ?;
--          UPDATE accounts SET pin_hash = ?, failed_attempts = 0 WHERE account_no = ?;
--          UPDATE accounts SET is_locked = FALSE, failed_attempts = 0 WHERE account_no = ?;
-- DELETE : DELETE FROM transactions WHERE account_no = ?;                   -- child rows first (foreign key)
--          DELETE FROM accounts WHERE account_no = ?;
-- ---------------------------------------------------------------------------
