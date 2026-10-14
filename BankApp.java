import java.util.InputMismatchException;
import java.util.Scanner;

/** Menu and input handling only. */
public class BankApp {
    private static final Scanner sc = new Scanner(System.in);
    private static final Bank bank = new Bank();

    public static void main(String[] args) {
        int choice = 0;
        do {
            printMenu();
            try {
                choice = readInt("Enter choice: ");
                switch (choice) {
                    case 1: openAccount(); break;
                    case 2: deposit(); break;
                    case 3: withdraw(); break;
                    case 4: transfer(); break;
                    case 5: statement(); break;
                    case 6: System.out.println("Thank you for using SecureBank."); break;
                    case 7: applyInterest(); break;
                    case 8: bank.listAccounts(); break;
                    default: System.out.println("Invalid choice. Pick 1-8.");
                }
            } catch (InsufficientFundsException e) {
                System.out.println("Transaction failed: " + e.getMessage());
                System.out.println("Shortfall: Rs. " + String.format("%.0f", e.getShortfall()));
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (InputMismatchException e) {
                System.out.println("Error: please enter a valid number.");
            } finally {
                if (choice != 6) {
                    System.out.println();
                }
            }
        } while (choice != 6);
        sc.close();
    }

    private static void printMenu() {
        System.out.println("===== SecureBank =====");
        System.out.println("1. Open Account   2. Deposit    3. Withdraw");
        System.out.println("4. Transfer       5. Statement  6. Exit");
        System.out.println("7. Apply Interest (Savings)     8. List Accounts");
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

    /** FR-6: up to 3 PIN tries using a loop; account locks after 3 wrong attempts. */
    private static boolean authenticate(Account acc) {
        if (acc.isLocked()) {
            System.out.println("Account " + acc.getAccountNumber() + " is LOCKED. Contact the bank.");
            return false;
        }
        while (!acc.isLocked()) {
            String pin = readLine("Enter PIN: ");
            if (acc.verifyPin(pin)) {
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

    // ---------- menu actions ----------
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

    private static void deposit() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        double amt = readDouble("Amount: ");
        acc.deposit(amt);
        System.out.println("Deposited. New balance: Rs. " + String.format("%.2f", acc.getBalance()));
    }

    private static void withdraw() throws InsufficientFundsException {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        double amt = readDouble("Amount: ");
        acc.withdraw(amt);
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

    private static void statement() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        acc.displayDetails();
        acc.showLastTransactions();
    }

    private static void applyInterest() {
        Account acc = readAccount("Account No: ");
        if (!authenticate(acc)) return;
        if (acc instanceof SavingsAccount) {
            double interest = ((SavingsAccount) acc).applyInterest();
            System.out.println("Interest of Rs. " + String.format("%.2f", interest)
                    + " credited. New balance: Rs. " + String.format("%.2f", acc.getBalance()));
        } else {
            System.out.println("Interest applies to Savings accounts only.");
        }
    }
}
