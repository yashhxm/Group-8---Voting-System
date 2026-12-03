package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

/**
 * @author Rudy Anonuevo
 */
public class ElectionFrame extends JFrame implements ActionListener {
    private final VotingManager manager;
    private JTextField txtTitle;
    private JLabel lbHeader, lbTitleLabel, lbStatusLabel, lbStatus, lbInfo, lbHint;
    private JButton btnSaveTitle, btnStart, btnClose, btnReset, btnRefresh;

    ElectionFrame(VotingManager manager) {
        this.manager = manager;
        setTitle("Election Control [Admin Only]");
        setSize(460, 340);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbHeader = new JLabel("Election Control");
        lbHeader.setBounds(10, 5, 250, 30);
        add(lbHeader);

        lbTitleLabel = new JLabel("Election Title:");
        lbTitleLabel.setBounds(10, 45, 100, 30);
        add(lbTitleLabel);

        txtTitle = new JTextField();
        txtTitle.setBounds(110, 45, 220, 30);
        add(txtTitle);

        btnSaveTitle = new JButton("Save Title");
        btnSaveTitle.setBounds(340, 45, 100, 30);
        add(btnSaveTitle);

        lbStatusLabel = new JLabel("Status:");
        lbStatusLabel.setBounds(10, 95, 100, 30);
        add(lbStatusLabel);

        lbStatus = new JLabel("");
        lbStatus.setBounds(110, 95, 330, 30);
        add(lbStatus);

        lbInfo = new JLabel("");
        lbInfo.setBounds(10, 130, 430, 25);
        add(lbInfo);

        btnStart = new JButton("Start Election");
        btnStart.setBounds(10, 175, 130, 35);
        add(btnStart);

        btnClose = new JButton("Close Election");
        btnClose.setBounds(150, 175, 130, 35);
        add(btnClose);

        btnReset = new JButton("Reset (Clear Votes)");
        btnReset.setBounds(290, 175, 150, 35);
        add(btnReset);

        btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(10, 225, 130, 30);
        add(btnRefresh);

        lbHint = new JLabel("Candidates and the title can only be changed while the election is Not Started.");
        lbHint.setBounds(10, 270, 440, 20);
        add(lbHint);

        btnSaveTitle.addActionListener(this);
        btnStart.addActionListener(this);
        btnClose.addActionListener(this);
        btnReset.addActionListener(this);
        btnRefresh.addActionListener(this);

        refreshAll();
    }

    private void refreshAll() {
        String error = manager.loadDataFromDatabase();
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
        }
        String status = manager.getElectionStatus();
        txtTitle.setText(manager.getElectionTitle());
        lbStatus.setText(status);
        lbInfo.setText("Candidates: " + manager.getCandidates().size() + "   |   Registered voters: "
                + manager.getRegisteredCount() + "   |   Votes cast: " + manager.getVotesCast());

        boolean notStarted = VotingManager.STATUS_NOT_STARTED.equals(status);
        btnSaveTitle.setEnabled(notStarted);
        txtTitle.setEnabled(notStarted);
        btnStart.setEnabled(notStarted);
        btnClose.setEnabled(VotingManager.STATUS_OPEN.equals(status));
        btnReset.setEnabled(!notStarted);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!manager.isAdmin()) return;

        if (e.getSource() == btnRefresh) {
            refreshAll();
        } else if (e.getSource() == btnSaveTitle) {
            try {
                manager.setElectionTitle(txtTitle.getText().trim());
                refreshAll();
                JOptionPane.showMessageDialog(this, "Election title saved to the database");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnStart) {
            int confirm = JOptionPane.showConfirmDialog(this, "Start the election? Candidates can no longer be changed afterwards.", "Confirm Start", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    manager.startElection();
                    refreshAll();
                    JOptionPane.showMessageDialog(this, "The election is now OPEN. Voters can cast their votes.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Start", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else if (e.getSource() == btnClose) {
            int confirm = JOptionPane.showConfirmDialog(this, "Close the election? No more votes will be accepted and results become public.", "Confirm Close", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    manager.closeElection();
                    refreshAll();
                    JOptionPane.showMessageDialog(this, "The election is now CLOSED. Results are available.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Close", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else if (e.getSource() == btnReset) {
            int confirm = JOptionPane.showConfirmDialog(this, "Delete ALL votes and return the election to 'Not Started'?\nVoters and candidates are kept.", "Confirm Reset", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    manager.resetElection();
                    refreshAll();
                    JOptionPane.showMessageDialog(this, "Election reset. All votes were cleared.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }
}
