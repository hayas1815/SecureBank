import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** UPDATE: change holder name or PIN (PIN required), or unlock a locked account (admin). */
public class UpdateAccount extends JFrame {
    JComboBox<String> choice;
    JLabel ttype, tbalance, tstatus;
    JTextField tname;
    JPasswordField tcurrent, tnew;

    UpdateAccount(String preselect) {
        setTitle("SecureBank - Update Account");
        Ui.heading(this, "Update Account Detail", 170, 20, 450);

        Ui.label(this, "Account No", 60, 90, 150, 30);
        choice = new JComboBox<>();
        choice.setBounds(250, 90, 200, 30);
        add(choice);
        try {
            for (Object[] r : Ui.bank.accountRows()) {
                choice.addItem(String.valueOf(r[0]));
            }
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
        if (preselect != null) {
            choice.setSelectedItem(preselect);
        }

        Ui.label(this, "Type", 60, 140, 150, 30);
        ttype = Ui.label(this, "", 250, 140, 250, 30);
        Ui.label(this, "Balance", 60, 180, 150, 30);
        tbalance = Ui.label(this, "", 250, 180, 250, 30);
        Ui.label(this, "Status", 60, 220, 150, 30);
        tstatus = Ui.label(this, "", 250, 220, 250, 30);

        Ui.label(this, "Holder Name", 60, 270, 150, 30);
        tname = Ui.field(this, 250, 270, 200, 30);
        Ui.label(this, "New PIN (optional)", 60, 320, 190, 30);
        tnew = Ui.password(this, 250, 320, 200, 30);
        Ui.label(this, "Current PIN", 60, 370, 150, 30);
        tcurrent = Ui.password(this, 250, 370, 200, 30);

        JButton update = Ui.button(this, "UPDATE", 330, 440, 130, 40);
        update.addActionListener(e -> save());
        JButton unlock = Ui.button(this, "UNLOCK", 185, 440, 130, 40);
        unlock.addActionListener(e -> unlock());
        JButton back = Ui.button(this, "BACK", 40, 440, 130, 40);
        back.addActionListener(e -> {
            setVisible(false);
            dispose();
            new MainClass();
        });

        choice.addActionListener(e -> load());
        Ui.frame(this, 620, 540);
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
            ttype.setText(a.getType());
            tbalance.setText(Ui.rs(a.getBalance()));
            tstatus.setText(a.getStatus());
            tname.setText(a.getHolderName());
            tcurrent.setText("");
            tnew.setText("");
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    private void save() {
        try {
            Account a = current();
            if (a == null) {
                Ui.error("No account selected.");
                return;
            }
            if (!Ui.checkPin(a, new String(tcurrent.getPassword()))) {
                load();
                return;
            }
            String newName = tname.getText().trim();
            String newPin = new String(tnew.getPassword());
            if (!newName.equals(a.getHolderName())) {
                Ui.bank.updateHolderName(a, newName);
            }
            if (!newPin.isEmpty()) {
                Ui.bank.changePin(a, newPin);
            }
            Ui.info("Details updated successfully");
            load();
        } catch (IllegalArgumentException | DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    private void unlock() {
        try {
            Account a = current();
            if (a == null) return;
            if (!a.isLocked()) {
                Ui.info("Account " + a.getAccountNumber() + " is not locked.");
                return;
            }
            Ui.bank.unlock(a);
            Ui.info("Account " + a.getAccountNumber() + " unlocked.");
            load();
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    public static void main(String[] args) {
        new UpdateAccount(null);
    }
}
