import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** READ: lists accounts, searches by account number, shows the transaction history, prints. */
public class ViewAccounts extends JFrame {
    private static final String[] COLUMNS = { "Account No", "Holder Name", "Type", "Balance (Rs.)", "Status" };
    JTable table;
    JComboBox<String> choice;

    ViewAccounts() {
        setTitle("SecureBank - View Accounts");
        Ui.label(this, "Search by Account No", 20, 20, 180, 25);
        choice = new JComboBox<>();
        choice.setBounds(210, 20, 150, 28);
        add(choice);

        JButton search = Ui.button(this, "Search", 20, 65, 100, 28);
        JButton all = Ui.button(this, "Show All", 130, 65, 100, 28);
        JButton stmt = Ui.button(this, "Statement", 240, 65, 110, 28);
        JButton print = Ui.button(this, "Print", 360, 65, 90, 28);
        JButton upd = Ui.button(this, "Update", 460, 65, 100, 28);
        JButton back = Ui.button(this, "Back", 570, 65, 90, 28);

        table = new JTable(new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        JScrollPane jp = new JScrollPane(table);
        jp.setBounds(0, 110, 800, 440);
        add(jp);

        loadAll();

        search.addActionListener(e -> {
            int no = Ui.accountNo(String.valueOf(choice.getSelectedItem()));
            if (no < 0) return;
            DefaultTableModel m = (DefaultTableModel) table.getModel();
            m.setRowCount(0);
            for (Object[] r : Ui.bank.accountRows()) {
                if ((Integer) r[0] == no) m.addRow(r);
            }
        });
        all.addActionListener(e -> loadAll());
        stmt.addActionListener(e -> showStatement());
        print.addActionListener(e -> {
            try {
                table.print();
            } catch (Exception ex) {
                Ui.error("Could not print: " + ex.getMessage());
            }
        });
        upd.addActionListener(e -> {
            Object sel = choice.getSelectedItem();
            setVisible(false);
            dispose();
            new UpdateAccount(sel == null ? null : String.valueOf(sel));
        });
        back.addActionListener(e -> {
            setVisible(false);
            dispose();
            new MainClass();
        });

        Ui.frame(this, 800, 590);
    }

    private void loadAll() {
        try {
            DefaultTableModel m = (DefaultTableModel) table.getModel();
            m.setRowCount(0);
            choice.removeAllItems();
            List<Object[]> rows = Ui.bank.accountRows();
            for (Object[] r : rows) {
                m.addRow(r);
                choice.addItem(String.valueOf(r[0]));
            }
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    /** Shows the last 5 transactions (from the fixed-size array) and the full history (from the table). */
    private void showStatement() {
        int row = table.getSelectedRow();
        int no = row >= 0 ? (Integer) table.getValueAt(row, 0) : Ui.accountNo(String.valueOf(choice.getSelectedItem()));
        if (no < 0) return;
        try {
            Account acc = Ui.bank.findAccount(no);
            if (acc == null) {
                Ui.error("Account " + no + " not found.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Account ").append(no).append(" - ").append(acc.getHolderName())
              .append(" (").append(acc.getType()).append(")\n");
            sb.append("Balance: ").append(Ui.rs(acc.getBalance())).append("   Status: ").append(acc.getStatus()).append("\n\n");
            sb.append("Last transactions:\n");
            String[] last = acc.getLastTransactions();
            for (int i = 0; i < last.length; i++) {
                sb.append(i + 1).append(". ").append(last[i]).append("\n");
            }
            javax.swing.JTextArea area = new javax.swing.JTextArea(sb.toString(), 14, 52);
            area.setEditable(false);
            area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
            javax.swing.JOptionPane.showMessageDialog(this, new JScrollPane(area), "Statement",
                    javax.swing.JOptionPane.PLAIN_MESSAGE);
        } catch (DatabaseException ex) {
            Ui.error(ex.getMessage());
        }
    }

    public static void main(String[] args) {
        new ViewAccounts();
    }
}
