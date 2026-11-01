import java.awt.Color;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Small helpers shared by all screens, so each screen only describes its own layout. */
class Ui {
    static final Color NAVY  = new Color(20, 40, 90);
    static final Color LIGHT = new Color(232, 240, 252);
    static final Color FIELD = new Color(255, 255, 255);

    /** One shared Bank object; every screen talks to the database through it. */
    static final Bank bank = new Bank();

    private Ui() { }

    static JLabel label(JFrame f, String text, int x, int y, int w, int h) {
        JLabel l = new JLabel(text);
        l.setBounds(x, y, w, h);
        l.setFont(new Font("SansSerif", Font.BOLD, 15));
        f.add(l);
        return l;
    }

    static JLabel heading(JFrame f, String text, int x, int y, int w) {
        JLabel l = new JLabel(text);
        l.setBounds(x, y, w, 40);
        l.setFont(new Font("Serif", Font.BOLD, 26));
        l.setForeground(NAVY);
        f.add(l);
        return l;
    }

    static JTextField field(JFrame f, int x, int y, int w, int h) {
        JTextField t = new JTextField();
        t.setBounds(x, y, w, h);
        t.setBackground(FIELD);
        f.add(t);
        return t;
    }

    static JPasswordField password(JFrame f, int x, int y, int w, int h) {
        JPasswordField t = new JPasswordField();
        t.setBounds(x, y, w, h);
        f.add(t);
        return t;
    }

    static JButton button(JFrame f, String text, int x, int y, int w, int h) {
        JButton b = new JButton(text);
        b.setBounds(x, y, w, h);
        b.setBackground(Color.BLACK);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        f.add(b);
        return b;
    }

    static void frame(JFrame f, int w, int h) {
        f.setSize(w, h);
        f.setLocationRelativeTo(null);
        f.setLayout(null);
        f.getContentPane().setBackground(LIGHT);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setVisible(true);
    }

    static void info(String msg) {
        JOptionPane.showMessageDialog(null, msg, "SecureBank", JOptionPane.INFORMATION_MESSAGE);
    }

    static void error(String msg) {
        JOptionPane.showMessageDialog(null, msg, "SecureBank", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirm(String msg) {
        return JOptionPane.showConfirmDialog(null, msg, "Confirm", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    static String rs(double v) {
        return String.format("Rs. %.2f", v);
    }

    /** Parses a whole-number account number; shows a message and returns -1 if it is not valid. */
    static int accountNo(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            error("Please enter a valid account number.");
            return -1;
        }
    }

    /** Parses an amount; shows a message and returns NaN if it is not a number. */
    static double amount(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            error("Please enter a valid amount.");
            return Double.NaN;
        }
    }

    /**
     * Checks the PIN. Wrong attempts and the lock are saved to the database,
     * so a locked account stays locked after restart.
     */
    static boolean checkPin(Account acc, String pin) {
        if (acc.isLocked()) {
            error("Account " + acc.getAccountNumber() + " is LOCKED. Ask the admin to unlock it (Update Account).");
            return false;
        }
        boolean ok = acc.verifyPin(pin);
        bank.saveSecurity(acc);
        if (ok) {
            return true;
        }
        if (acc.isLocked()) {
            error("Wrong PIN. The account has been LOCKED.");
        } else {
            error("Wrong PIN. Attempts left: " + acc.attemptsLeft());
        }
        return false;
    }
}
