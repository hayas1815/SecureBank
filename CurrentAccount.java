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
}
