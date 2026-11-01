import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Admin login. The credentials are checked against the admin_users table (hashed password). */
public class Login extends JFrame implements ActionListener {
    JTextField tusername;
    JPasswordField tpassword;
    JButton login, back;

    Login() {
        setTitle("SecureBank - Login");
        Ui.heading(this, "Admin Login", 120, 20, 300);

        Ui.label(this, "Username", 60, 90, 100, 30);
        tusername = Ui.field(this, 170, 90, 200, 30);

        Ui.label(this, "Password", 60, 140, 100, 30);
        tpassword = Ui.password(this, 170, 140, 200, 30);

        login = Ui.button(this, "LOGIN", 170, 200, 200, 35);
        login.addActionListener(this);
        back = Ui.button(this, "BACK", 170, 245, 200, 35);
        back.addActionListener(this);

        getRootPane().setDefaultButton(login);          // pressing Enter = LOGIN
        Ui.frame(this, 440, 360);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == login) {
            try {
                if (Ui.bank.login(tusername.getText().trim(), new String(tpassword.getPassword()))) {
                    setVisible(false);
                    dispose();
                    new MainClass();
                } else {
                    Ui.error("Invalid username or password");
                }
            } catch (DatabaseException ex) {
                Ui.error(ex.getMessage());
            }
        } else {
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        new Login();
    }
}
