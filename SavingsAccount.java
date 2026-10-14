public class SavingsAccount extends Account {
    public static final double MIN_BALANCE = 1000.0;          // final: cannot change
    public static final double INTEREST_RATE = 0.04;          // 4% yearly

    public SavingsAccount(int accountNumber, String holderName, String pin, double openingBalance) {
        super(accountNumber, holderName, pin, openingBalance);   // constructor chaining
        if (openingBalance < MIN_BALANCE) {
            throw new IllegalArgumentException(
                    "Savings account needs an opening balance of at least Rs. " + format(MIN_BALANCE));
        }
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
        double interest = getBalance() * INTEREST_RATE;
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
