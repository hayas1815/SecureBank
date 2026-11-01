import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** UPDATE: deposit, withdraw, transfer and apply interest. Every operation asks for the PIN. */
public class Transactions extends JFrame {
    JComboBox<String> top;
    JTextField tacc, tamount, tto;
    JPasswordField tpin;
    JLabel toLabel, result;

    Transactions() {
        setTitle("SecureBank - Transactions");
        Ui.heading(this, "Transactions", 210, 20, 300);

        Ui.label(this, "Operation", 60, 90, 150, 30);
        top = new JComboBox<>(new String[] { "Deposit", "Withdraw", "Transfer", "Apply Interest (Savings)" });
        top.setBounds(230, 90, 240, 30);
        add(top);

        Ui.label(this, "Account No", 60, 140, 150, 30);
        tacc = Ui.field(this, 230, 140, 240, 30);

        Ui.label(this, "PIN", 60, 190, 150, 30);
        tpin = Ui.password(this, 230, 190, 240, 30);

        Ui.label(this, "Amount (Rs.)", 60, 240, 150, 30);
        tamount = Ui.field(this, 230, 240, 240, 30);

        toLabel = Ui.label(this, "To Account No", 60, 290, 150, 30);
        tto = Ui.field(this, 230, 290, 240, 30);

        result = Ui.label(this, " ", 60, 345, 520, 60);
        result.setVerticalAlignment(javax.swing.SwingConstants.TOP);

        JButton go = Ui.button(this, "EXECUTE", 330, 430, 140, 40);
        go.addActionListener(e -> execute());
        JButton back = Ui.button(this, "BACK", 170, 430, 140, 40);
        back.addActionListener(e -> {
            setVisible(false);
            dispose();
            new MainClass();
        });

        top.addActionListener(e -> {
            int i = top.getSelectedIndex();
            tto.setEnabled(i == 2);
            toLabel.setEnabled(i == 2);
            tamount.setEnabled(i != 3);
        });
        tto.setEnabled(false);
        toLabel.setEnabled(false);

        Ui.frame(this, 640, 540);
    }

    private void execute() {
        int no = Ui.accountNo(tacc.getText());
        if (no < 0) return;
        int op = top.getSelectedIndex();
        try {
            Account acc = Ui.bank.findAccount(no);
            if (acc == null) {
                Ui.error("Account " + no + " not found.");
                return;
            }
            if (!Ui.checkPin(acc, new String(tpin.getPassword()))) {
                return;
            }
            if (op == 3) {                                         // Apply Interest
                if (!(acc instanceof SavingsAccount)) {
                    Ui.error("Interest applies to Savings accounts only.");
                    return;
                }
                double i = Ui.bank.applyInterest((SavingsAccount) acc);
                result.setText("Interest of " + Ui.rs(i) + " credited. New balance: " + Ui.rs(acc.getBalance()));
                return;
            }
            double amt = Ui.amount(tamount.getText());
            if (Double.isNaN(amt)) return;
            if (op == 0) {
                Ui.bank.deposit(acc, amt);
                result.setText("Deposited " + Ui.rs(amt) + ". New balance: " + Ui.rs(acc.getBalance()));
            } else if (op == 1) {
                Ui.bank.withdraw(acc, amt);
                result.setText("Withdrawn " + Ui.rs(amt) + ". New balance: " + Ui.rs(acc.getBalance()));
            } else {
                int toNo = Ui.accountNo(tto.getText());
                if (toNo < 0) return;
                Account to = Ui.bank.findAccount(toNo);
                if (to == null) {
                    Ui.error("Account " + toNo + " not found.");
                    return;
                }
                Ui.bank.transfer(acc, to, amt);
                result.setText("Transferred " + Ui.rs(amt) + " to A/C " + toNo
                        + ". New balance: " + Ui.rs(acc.getBalance()));
            }
        } catch (InsufficientFundsException ex) {
            Ui.error(ex.getMessage() + "\nShortfall: " + Ui.rs(ex.getShortfall()));
            result.setText("Transaction failed. Nothing was changed.");
        } catch (IllegalArgumentException | DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    public static void main(String[] args) {
        new Transactions();
    }
}
