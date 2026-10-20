# SecureBank - Java + MySQL (JDBC) CRUD Project

A console banking application in Java that stores everything in a MySQL database
through JDBC. It demonstrates **Create, Read, Update and Delete (CRUD)** operations
together with OOP concepts (inheritance, overriding, polymorphism, custom exceptions).

## Quick start (for evaluators)

Requirements: JDK 8+ and MySQL Server 8.x running on localhost:3306.

Open a terminal in this folder and run:

    javac BankApp.java
    java -cp ".;lib/*" BankApp

On Linux/macOS use `java -cp ".:lib/*" BankApp` instead.

Enter your own MySQL user and password when asked. The program creates the `securebank` database and tables automatically, then shows the menu. The MySQL Connector/J driver is already included in the `lib` folder.
## Project structure

| File | Purpose |
|------|---------|
| `BankApp.java` | The single Java file: menu, OOP classes and all JDBC code |
| `schema.sql` | Database and table definitions (also lists the SQL used) |
| `lib/` | MySQL Connector/J driver jar (JDBC connector) |
| `README.md` | This file |

## CRUD in the application

| Operation | Menu option | SQL used |
|-----------|-------------|----------|
| **Create** | 1. Open Account | `INSERT` |
| **Read** | 2. View Account, 3. Statement, 4. List All Accounts | `SELECT` |
| **Update** | 5. Deposit, 6. Withdraw, 7. Transfer, 8. Update Holder Name, 9. Change PIN, 10. Apply Interest | `UPDATE` |
| **Delete** | 11. Close Account | `DELETE` |

## Features

- Savings account: minimum balance Rs. 1000, 4% yearly interest
- Current account: overdraft up to Rs. 5000
- Custom checked `InsufficientFundsException` with the shortfall amount
- PIN check before every operation; account locks after 3 wrong attempts (saved in the database)
- PINs are stored as SHA-256 hashes, never as plain text
- Last 5 transactions shown from a fixed-size array filled from the database
- Transfer, account creation and account closing each run as one JDBC transaction
  (`commit` on success, `rollback` on any failure)
- All SQL uses `PreparedStatement` (protects against SQL injection)

## Requirements

- JDK 8 or later
- MySQL Server 8.x (running on `localhost:3306`)
- MySQL Connector/J jar inside the `lib` folder

## Setup

1. Install and start MySQL Server. Remember the root password.
2. The connector is already included in `lib`. If the jar is missing, download it. In PowerShell, from the project folder:

```
mkdir lib -Force
Invoke-WebRequest -Uri https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar -OutFile lib\mysql-connector-j-8.4.0.jar
```

   (or download "Platform Independent" from https://dev.mysql.com/downloads/connector/j/ and copy the jar into `lib`)
3. Database creation is optional: the program creates the `securebank` database and
   tables automatically on first run. To create them yourself instead:

```
mysql -u root -p < schema.sql
```

## Compile and run (from the project folder, in the terminal)

Windows (PowerShell or Command Prompt):

```
javac BankApp.java
java -cp ".;lib/*" BankApp
```

Linux / macOS:

```
javac BankApp.java
java -cp ".:lib/*" BankApp
```

The program asks for your MySQL user and password, then shows the menu.
If port or host differ from `localhost:3306`, change `HOST` / `PORT` at the top of the
`DBConnection` class in `BankApp.java`.

## Sample session

```
MySQL user [root]: root
MySQL password: ********
Connected to MySQL.

===== SecureBank =====
CREATE : 1. Open Account
READ   : 2. View Account   3. Statement (last 5)   4. List All Accounts
UPDATE : 5. Deposit   6. Withdraw   7. Transfer
         8. Update Holder Name   9. Change PIN   10. Apply Interest
DELETE : 11. Close Account
0. Exit
Enter choice: 6
Account No: 1001
Enter PIN: ****
Amount: 9500
Transaction failed: Savings account must keep Rs. 1000 minimum.
Shortfall: Rs. 2300
```

## Notes

- Account numbers are generated automatically: Savings start at 1001, Current at 2001.
- Closing an account pays out the remaining balance and permanently deletes the account
  and its transactions. An account in overdraft cannot be closed until the overdraft is cleared.
- Your MySQL password is typed at start-up and is never stored in the code or the repository.

