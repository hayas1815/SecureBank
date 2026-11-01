# SecureBank - Java Swing + MySQL (JDBC) Application

A desktop banking application in Java (Swing GUI) that stores all data in a MySQL database through JDBC.
It demonstrates Create, Read, Update and Delete (CRUD) with core OOP concepts: inheritance, abstract classes,
method overriding, polymorphism, constructor chaining, encapsulation, `final` constants and a custom exception.

## Quick start (for evaluators)

Requirements: JDK 8 or later, and MySQL Server 8.x running on `localhost:3306`.

Open a terminal in this folder and run:

    javac -cp ".;lib/*" Splash.java
    java -cp ".;lib/*" Splash

On Linux/macOS use `:` instead of `;` (`-cp ".:lib/*"`). 

1. The splash screen appears, then the app connects to MySQL. If the connection fails it asks for your MySQL user and password
   (or copy `db.properties.example` to `db.properties` and fill it in once).
2. The database `securebank` and all tables are created automatically.
3. Log in with **admin / admin123**.

The MySQL Connector/J driver is already included in the `lib` folder.

## Project structure

| File | Purpose |
|------|---------|
| `Splash.java` | Entry point: splash screen, connects to MySQL, opens Login |
| `Login.java` | Admin login (checked against `admin_users`, hashed password) |
| `MainClass.java` | Home screen with one button per module |
| `AddAccount.java` | CREATE: open a Savings or Current account |
| `ViewAccounts.java` | READ: list, search, statement (last 5 transactions), print |
| `Transactions.java` | UPDATE: deposit, withdraw, transfer, apply interest (PIN required) |
| `UpdateAccount.java` | UPDATE: change holder name / PIN, unlock a locked account |
| `RemoveAccount.java` | DELETE: close an account (PIN and confirmation required) |
| `Account.java`, `SavingsAccount.java`, `CurrentAccount.java` | OOP model (abstract parent + two children) |
| `InsufficientFundsException.java`, `DatabaseException.java` | Custom exceptions |
| `Bank.java` | Business operations; rules run through polymorphism |
| `AccountDAO.java` | All SQL (every statement is a `PreparedStatement`) |
| `DBConnection.java` | JDBC connection, creates database and tables |
| `Ui.java` | Shared GUI helpers |
| `schema.sql` | Database and table definitions and the SQL used for each operation |
| `lib/` | MySQL Connector/J (JDBC driver) |

## CRUD in the application

| Operation | Screen | SQL |
|-----------|--------|-----|
| Create | Open Account | `INSERT` |
| Read | View Accounts (list, search, statement) | `SELECT` |
| Update | Transactions, Update Account | `UPDATE` |
| Delete | Close Account | `DELETE` |

## Features and rules

- Savings account: minimum balance Rs. 1000, 4% yearly interest.
- Current account: overdraft up to Rs. 5000.
- PIN check before every transaction; the account locks after 3 wrong attempts (saved in the database). The admin can unlock it in Update Account.
- PINs and the admin password are stored as SHA-256 hashes, never as plain text.
- Transfer, account creation and account closing each run as one JDBC transaction (commit on success, rollback on failure).
- Last 5 transactions are shown from a fixed-size array filled from the database.
- Custom checked `InsufficientFundsException` carries the shortfall amount.
- All queries use `PreparedStatement`, so typed text cannot change the SQL (no SQL injection).

## Notes

- Account numbers: Savings start at 1001, Current at 2001.
- If MySQL is not on `localhost:3306`, set `host` and `port` in `db.properties`.

