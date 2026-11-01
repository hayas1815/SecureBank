import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;

/** DELETE: closes an account and removes its transactions (one JDBC transaction). */
public class RemoveAccount extends JFrame {
    JComboBox<String> choice;
    JLabel tname, ttype, tbalance;
    JPasswordField tpin;

    RemoveAccount() {
        setTitle("SecureBank - Close Account");
        Ui.heading(this, "Close Account", 190, 20, 300);

        Ui.label(this, "Account No", 60, 90, 150, 30);
        choice = new JComboBox<>();
        choice.setBounds(230, 90, 200, 30);
        add(choice);
        try {
            for (Object[] r : Ui.bank.accountRows()) {
                choice.addItem(String.valueOf(r[0]));
            }
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }

        Ui.label(this, "Holder Name", 60, 140, 150, 30);
        tname = Ui.label(this, "", 230, 140, 250, 30);
        Ui.label(this, "Type", 60, 180, 150, 30);
        ttype = Ui.label(this, "", 230, 180, 250, 30);
        Ui.label(this, "Balance", 60, 220, 150, 30);
        tbalance = Ui.label(this, "", 230, 220, 250, 30);
        Ui.label(this, "PIN", 60, 280, 150, 30);
        tpin = Ui.password(this, 230, 280, 200, 30);

        JButton del = Ui.button(this, "DELETE", 300, 350, 130, 40);
        del.addActionListener(e -> delete());
        JButton back = Ui.button(this, "BACK", 140, 350, 130, 40);
        back.addActionListener(e -> {
            setVisible(false);
            dispose();
            new MainClass();
        });

        choice.addActionListener(e -> load());
        Ui.frame(this, 560, 450);
        load();
    }

    private Account current() {
        Object sel = choice.getSelectedItem();
        if (sel == null) return null;
        return Ui.bank.findAccount(Integer.parseInt(sel.toString()));
    }

    private void load() {
        try {
            Account a = current();
            if (a == null) return;
            tname.setText(a.getHolderName());
            ttype.setText(a.getType());
            tbalance.setText(Ui.rs(a.getBalance()));
            tpin.setText("");
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    private void delete() {
        try {
            Account a = current();
            if (a == null) {
                Ui.error("No account selected.");
                return;
            }
            if (!Ui.checkPin(a, new String(tpin.getPassword()))) {
                load();
                return;
            }
            if (a.getBalance() < 0) {
                Ui.error("Clear the overdraft of " + Ui.rs(-a.getBalance()) + " before closing this account.");
                return;
            }
            if (!Ui.confirm("Close account " + a.getAccountNumber() + " and pay out " + Ui.rs(a.getBalance()) + "?")) {
                return;
            }
            double payout = Ui.bank.closeAccount(a);
            Ui.info("Account " + a.getAccountNumber() + " closed. " + Ui.rs(payout) + " paid out.");
            setVisible(false);
            dispose();
            new MainClass();
        } catch (IllegalArgumentException | DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    public static void main(String[] args) {
        new RemoveAccount();
    }
}
