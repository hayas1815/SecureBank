import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Home screen after login: one button per module. */
public class MainClass extends JFrame {

    MainClass() {
        setTitle("SecureBank - Home");
        JLabel head = Ui.heading(this, "SecureBank - Banking Management System", 0, 25, 700);
        head.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel sub = Ui.label(this, "Choose an operation", 0, 75, 700, 25);
        sub.setHorizontalAlignment(SwingConstants.CENTER);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 15));

        JButton add = Ui.button(this, "Open Account", 90, 130, 240, 55);
        add.addActionListener(e -> go(new AddAccount()));
        JButton view = Ui.button(this, "View Accounts", 370, 130, 240, 55);
        view.addActionListener(e -> go(new ViewAccounts()));
        JButton txn = Ui.button(this, "Transactions", 90, 215, 240, 55);
        txn.addActionListener(e -> go(new Transactions()));
        JButton upd = Ui.button(this, "Update Account", 370, 215, 240, 55);
        upd.addActionListener(e -> go(new UpdateAccount(null)));
        JButton rem = Ui.button(this, "Close Account", 90, 300, 240, 55);
        rem.addActionListener(e -> go(new RemoveAccount()));
        JButton out = Ui.button(this, "Logout", 370, 300, 240, 55);
        out.addActionListener(e -> go(new Login()));

        Ui.frame(this, 700, 470);
    }

    private void go(JFrame next) {
        setVisible(false);
        dispose();
    }

    public static void main(String[] args) {
        new MainClass();
    }
}
