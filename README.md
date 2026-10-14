# SecureBank

Console banking system in Java demonstrating inheritance, method overriding, polymorphism, custom exceptions and constructor chaining.

## Run
javac (Get-ChildItem *.java).Name
java BankApp

## Features
- Savings (min balance Rs. 1000, 4% interest) and Current (overdraft up to Rs. 5000) accounts
- Deposit, withdraw, transfer, statement (last 5 transactions)
- PIN check with account lock after 3 wrong attempts
- Custom checked InsufficientFundsException with shortfall amount

Java 8 or later. Only java.util and java.lang are used.
