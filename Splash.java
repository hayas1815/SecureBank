import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.sql.SQLException;

/** Entry point: shows the splash screen, connects to MySQL, then opens the Login screen. */
public class Splash extends JFrame {

    Splash() {
        setUndecorated(true);
        JPanel bg = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, new Color(15, 30, 80), getWidth(), getHeight(), new Color(40, 110, 190)));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        JLabel title = new JLabel("SecureBank", SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 54));
        title.setForeground(Color.WHITE);
        title.setBounds(0, 110, 700, 70);
        bg.add(title);

        JLabel sub = new JLabel("Banking Management System  |  Java + MySQL (JDBC)", SwingConstants.CENTER);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 17));
        sub.setForeground(new Color(220, 230, 250));
        sub.setBounds(0, 185, 700, 30);
        bg.add(sub);

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setBounds(200, 290, 300, 10);
        bg.add(bar);

        add(bg);
        setSize(700, 400);
        setLocationRelativeTo(null);
        setVisible(true);

        // Timer (not Thread.sleep) keeps the window responsive while the splash is shown.
        Timer t = new Timer(40, null);
        t.addActionListener(e -> {
            bar.setValue(bar.getValue() + 2);
            if (bar.getValue() >= 100) {
                t.stop();
                setVisible(false);
                dispose();
                startApp();
            }
        });
        t.start();
    }

    /** Connects to MySQL (asking for the login if needed) and opens the Login screen. */
    private void startApp() {
        DBConnection.loadConfig();
        while (true) {
            try {
                DBConnection.init();
                new Login();
                return;
            } catch (SQLException ex) {
                if (!askDatabaseLogin(ex.getMessage())) {
                    System.exit(0);
                }
            }
        }
    }

    private boolean askDatabaseLogin(String reason) {
        JTextField user = new JTextField(DBConnection.getUser());
        JPasswordField pass = new JPasswordField();
        Object[] form = {
            "Could not connect to MySQL:\n" + reason + "\n\nEnter your MySQL login:",
            "MySQL user", user, "MySQL password", pass };
        int r = JOptionPane.showConfirmDialog(null, form, "Connect to MySQL",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return false;
        }
        DBConnection.setLogin(user.getText().trim(), new String(pass.getPassword()));
        return true;
    }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(Splash::new);
    }
}
