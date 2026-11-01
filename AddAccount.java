import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** CREATE: opens a new Savings or Current account (INSERT). */
public class AddAccount extends JFrame {
    JTextField tname, tbalance;
    JPasswordField tpin, tpin2;
    JComboBox<String> ttype;
    JLabel tno;

    AddAccount() {
        setTitle("SecureBank - Open Account");
        Ui.heading(this, "Open New Account", 190, 20, 400);

        Ui.label(this, "Account Type", 60, 100, 150, 30);
        ttype = new JComboBox<>(new String[] { "Savings", "Current" });
        ttype.setBounds(230, 100, 200, 30);
        add(ttype);

        Ui.label(this, "Account No", 60, 150, 150, 30);
        tno = Ui.label(this, "", 230, 150, 200, 30);
        tno.setForeground(java.awt.Color.RED);
        ttype.addActionListener(e -> showNextNumber());

        Ui.label(this, "Holder Name", 60, 200, 150, 30);
        tname = Ui.field(this, 230, 200, 200, 30);

        Ui.label(this, "4-digit PIN", 60, 250, 150, 30);
        tpin = Ui.password(this, 230, 250, 200, 30);

        Ui.label(this, "Confirm PIN", 60, 300, 150, 30);
        tpin2 = Ui.password(this, 230, 300, 200, 30);

        Ui.label(this, "Opening Balance", 60, 350, 160, 30);
        tbalance = Ui.field(this, 230, 350, 200, 30);

        JLabel rule = Ui.label(this, "Savings: minimum Rs. 1000.   Current: overdraft up to Rs. 5000.", 60, 395, 500, 25);
        rule.setFont(rule.getFont().deriveFont(java.awt.Font.PLAIN, 13f));

        JButton add = Ui.button(this, "ADD", 300, 450, 130, 40);
        add.addActionListener(e -> save());
        JButton back = Ui.button(this, "BACK", 140, 450, 130, 40);
        back.addActionListener(e -> {
            setVisible(false);
            dispose();
            new MainClass();
        });

        Ui.frame(this, 600, 560);
        showNextNumber();
    }

    private void showNextNumber() {
        try {
            tno.setText(String.valueOf(Ui.bank.nextNumber(ttype.getSelectedIndex() == 0)));
        } catch (DatabaseException ex) {
            tno.setText("?");
        }
    }

    private void save() {
        String name = tname.getText().trim();
        String pin = new String(tpin.getPassword());
        String pin2 = new String(tpin2.getPassword());
        if (name.isEmpty()) {
            Ui.error("Holder name cannot be empty.");
            return;
        }
        if (!pin.matches("\\d{4}")) {
            Ui.error("PIN must be exactly 4 digits.");
            return;
        }
        if (!pin.equals(pin2)) {
            Ui.error("The two PINs do not match.");
            return;
        }
        double bal = Ui.amount(tbalance.getText());
        if (Double.isNaN(bal)) {
            return;
        }
        try {
            Account acc = Ui.bank.openAccount(ttype.getSelectedIndex() == 0, name, pin, bal);
            Ui.info("Account created successfully!\nAccount No: " + acc.getAccountNumber()
                    + "\nType: " + acc.getType() + "\nBalance: " + Ui.rs(acc.getBalance()));
            setVisible(false);
            dispose();
            new MainClass();
        } catch (IllegalArgumentException | DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    public static void main(String[] args) {
        new AddAccount();
    }
}
