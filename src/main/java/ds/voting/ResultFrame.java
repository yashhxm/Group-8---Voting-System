package ds.voting;

import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ResultFrame extends JFrame implements ActionListener {
    private final VotingManager manager;
    private DefaultTableModel resultModel;
    private JTable resultTable;
    private JScrollPane resultScroll, analyticsScroll;
    private JTextArea txtAnalytics;
    private JComboBox<String> cmbSort;
    private JLabel lbHeader, lbSort;
    private JButton btnRefresh;

    ResultFrame(VotingManager manager) {
        this.manager = manager;
        String[] columns = {"Candidate ID", "Name", "Party", "Votes", "Share (%)"};
        resultModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        setTitle(manager.isAdmin() ? "Results & Analytics [Admin]" : "Election Results");
        setSize(800, 560);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbHeader = new JLabel("");
        lbHeader.setBounds(10, 10, 760, 25);
        add(lbHeader);

        lbSort = new JLabel("Sort by:");
        lbSort.setBounds(10, 45, 60, 30);
        add(lbSort);

        cmbSort = new JComboBox<>(new String[]{"Votes (High to Low)", "Name (A-Z)", "Party", "Candidate ID"});
        cmbSort.setBounds(70, 45, 200, 30);
        add(cmbSort);

        btnRefresh = new JButton("Apply / Refresh");
        btnRefresh.setBounds(280, 45, 140, 30);
        add(btnRefresh);

        resultTable = new JTable(resultModel);
        resultScroll = new JScrollPane(resultTable);
        resultScroll.setBounds(10, 85, 760, 200);
        add(resultScroll);

        txtAnalytics = new JTextArea();
        txtAnalytics.setEditable(false);
        txtAnalytics.setFont(new Font("Monospaced", Font.PLAIN, 12));
        analyticsScroll = new JScrollPane(txtAnalytics);
        analyticsScroll.setBounds(10, 295, 760, 215);
        add(analyticsScroll);

        btnRefresh.addActionListener(this);

        refreshAll();
    }

    private void refreshAll() {
        String error = manager.loadDataFromDatabase();
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
        }

        lbHeader.setText("Election: " + manager.getElectionTitle() + "   [" + manager.getElectionStatus() + "]");
        resultModel.setRowCount(0);

        if (!manager.canViewResults()) {
            txtAnalytics.setText(manager.generateResultSummary());
            return;
        }

        int total = manager.getVotesCast();
        for (Candidate c : manager.getRankedCandidates(cmbSort.getSelectedIndex() + 1)) {
            resultModel.addRow(new Object[]{c.getCandidateId(), c.getName(), c.getParty(), c.getVoteCount(),
                total == 0 ? "0.0" : String.format("%.1f", c.getVoteCount() * 100.0 / total)});
        }

        try {
            txtAnalytics.setText(manager.isAdmin() ? manager.generateAnalytics()
                    : "=== FINAL RESULT ===\n\n" + manager.generateResultSummary() + "\n\nTotal votes cast: " + total);
        } catch (Exception ex) {
            txtAnalytics.setText(ex.getMessage());
        }
        txtAnalytics.setCaretPosition(0);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnRefresh) {
            refreshAll();
        }
    }
}
