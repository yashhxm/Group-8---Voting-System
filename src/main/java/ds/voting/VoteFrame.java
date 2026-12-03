package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * @author Rudy Anonuevo
 */
public class VoteFrame extends JFrame implements ActionListener {
    private final VotingManager manager;
    private DefaultTableModel ballotModel;
    private JTable ballotTable;
    private JScrollPane ballotScroll;
    private JLabel lbElection, lbStatus, lbHint;
    private JButton btnVote, btnRefresh;

    VoteFrame(VotingManager manager) {
        this.manager = manager;
        String[] columns = {"Candidate ID", "Name", "Party"};
        ballotModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        setTitle("Cast My Vote");
        setSize(650, 420);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbElection = new JLabel("");
        lbElection.setBounds(10, 10, 610, 30);
        add(lbElection);

        lbStatus = new JLabel("");
        lbStatus.setBounds(10, 40, 610, 30);
        add(lbStatus);

        ballotTable = new JTable(ballotModel);
        ballotScroll = new JScrollPane(ballotTable);
        ballotScroll.setBounds(10, 80, 615, 200);
        add(ballotScroll);

        btnVote = new JButton("Cast Vote");
        btnVote.setBounds(10, 295, 150, 35);
        add(btnVote);

        btnRefresh = new JButton("Refresh");
        btnRefresh.setBounds(170, 295, 120, 35);
        add(btnRefresh);

        lbHint = new JLabel("Select ONE candidate, then click Cast Vote. A vote cannot be changed.");
        lbHint.setBounds(10, 345, 610, 25);
        add(lbHint);

        btnVote.addActionListener(this);
        btnRefresh.addActionListener(this);

        refreshAll();
    }

    private void refreshAll() {
        String error = manager.loadDataFromDatabase();
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
        }

        lbElection.setText("Election: " + manager.getElectionTitle() + "   [" + manager.getElectionStatus() + "]");

        ballotModel.setRowCount(0);
        for (Candidate c : manager.getCandidates(VotingManager.SORT_NAME)) {
            ballotModel.addRow(new Object[]{c.getCandidateId(), c.getName(), c.getParty()});
        }

        Candidate myVote = manager.getMyVote();
        if (!VotingManager.STATUS_OPEN.equals(manager.getElectionStatus())) {
            lbStatus.setText(myVote != null ? "You voted for: " + myVote.getName() + " (" + myVote.getParty() + "). Voting is not open."
                                            : "Voting is not open right now.");
            btnVote.setEnabled(false);
        } else if (myVote != null || manager.hasVoted(manager.getUserId())) {
            lbStatus.setText(myVote != null ? "You have already voted for: " + myVote.getName() + " (" + myVote.getParty() + "). Thank you!"
                                            : "You have already voted. Thank you!");
            btnVote.setEnabled(false);
        } else {
            lbStatus.setText("Voting is OPEN. Select a candidate and click Cast Vote.");
            btnVote.setEnabled(true);
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnRefresh) {
            refreshAll();
        } else if (e.getSource() == btnVote) {
            if (!manager.isVoter()) return;
            int rowSelected = ballotTable.getSelectedRow();
            if (rowSelected != -1) {
                int id = Integer.parseInt(ballotModel.getValueAt(rowSelected, 0).toString());
                String name = ballotModel.getValueAt(rowSelected, 1).toString();
                String party = ballotModel.getValueAt(rowSelected, 2).toString();

                int confirm = JOptionPane.showConfirmDialog(this, "Vote for " + name + " (" + party + ")?\nThis cannot be changed afterwards.", "Confirm Vote", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        manager.castVote(id);
                        refreshAll();
                        JOptionPane.showMessageDialog(this, "Your vote has been recorded. Thank you for voting!");
                    } catch (Exception ex) {
                        refreshAll();
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Vote", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a candidate first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
