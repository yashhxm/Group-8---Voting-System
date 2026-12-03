package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * @author Zhea May Dagangon
 */
public class CandidateFrame extends JFrame implements ActionListener {
    private final VotingManager manager;
    private DefaultTableModel candidateModel;
    private JTable candidateTable;
    private JScrollPane candidateScroll;
    private JTextField txtCID, txtName, txtParty;
    private JLabel lbHeader, lbCID, lbName, lbParty, lbStatus, lbHint1, lbHint2;
    private JButton btnAdd, btnUpdate, btnDelete, btnSearch, btnRefresh;

    CandidateFrame(VotingManager manager) {
        this.manager = manager;
        String[] columns = {"Candidate ID", "Name", "Party"};
        candidateModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        setTitle("Manage Candidates [Admin Only]");
        setSize(900, 400);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbHeader = new JLabel("Candidate Information");
        lbHeader.setBounds(10, 5, 250, 30);
        add(lbHeader);

        lbCID = new JLabel("Candidate ID:");
        lbCID.setBounds(10, 45, 100, 30);
        add(lbCID);

        txtCID = new JTextField();
        txtCID.setBounds(110, 45, 270, 30);
        add(txtCID);

        lbName = new JLabel("Name:");
        lbName.setBounds(10, 85, 100, 30);
        add(lbName);

        txtName = new JTextField();
        txtName.setBounds(110, 85, 270, 30);
        add(txtName);

        lbParty = new JLabel("Party:");
        lbParty.setBounds(10, 125, 100, 30);
        add(lbParty);

        txtParty = new JTextField();
        txtParty.setBounds(110, 125, 270, 30);
        add(txtParty);

        btnAdd = new JButton("ADD");
        btnAdd.setBounds(10, 175, 85, 30);
        add(btnAdd);

        btnUpdate = new JButton("UPDATE");
        btnUpdate.setBounds(105, 175, 85, 30);
        add(btnUpdate);

        btnDelete = new JButton("DELETE");
        btnDelete.setBounds(200, 175, 85, 30);
        add(btnDelete);

        btnSearch = new JButton("SEARCH");
        btnSearch.setBounds(295, 175, 85, 30);
        add(btnSearch);

        btnRefresh = new JButton("Refresh / Show All");
        btnRefresh.setBounds(10, 220, 370, 30);
        add(btnRefresh);

        lbStatus = new JLabel("");
        lbStatus.setBounds(10, 265, 380, 20);
        add(lbStatus);

        lbHint1 = new JLabel("Search by Candidate ID or Name.");
        lbHint1.setBounds(10, 290, 380, 20);
        add(lbHint1);

        lbHint2 = new JLabel("Update: select a row, then type the new Name/Party.");
        lbHint2.setBounds(10, 313, 380, 20);
        add(lbHint2);

        candidateTable = new JTable(candidateModel);
        candidateScroll = new JScrollPane(candidateTable);
        candidateScroll.setBounds(400, 10, 480, 340);
        add(candidateScroll);

        btnAdd.addActionListener(this);
        btnUpdate.addActionListener(this);
        btnDelete.addActionListener(this);
        btnSearch.addActionListener(this);
        btnRefresh.addActionListener(this);

        refreshAll();
    }

    private void refreshAll() {
        String error = manager.loadDataFromDatabase();
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Error", JOptionPane.ERROR_MESSAGE);
        }
        showCandidates(manager.getCandidates());
        boolean notStarted = VotingManager.STATUS_NOT_STARTED.equals(manager.getElectionStatus());
        lbStatus.setText(notStarted ? "Election: Not Started (candidates can be edited)"
                                    : "Election: " + manager.getElectionStatus() + " (candidates are locked)");
    }

    private void showCandidates(ArrayList<Candidate> list) {
        candidateModel.setRowCount(0);
        for (Candidate c : list) {
            candidateModel.addRow(new Object[]{c.getCandidateId(), c.getName(), c.getParty()});
        }
    }

    private void clearFields() {
        txtCID.setText("");
        txtName.setText("");
        txtParty.setText("");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnAdd) {
            if (!manager.isAdmin()) return;
            String CID = txtCID.getText().trim();
            String Name = txtName.getText().trim();
            String Party = txtParty.getText().trim();

            if (!CID.isEmpty() && !Name.isEmpty() && !Party.isEmpty()) {
                try {
                    manager.addCandidate(Integer.parseInt(CID), Name, Party);
                    refreshAll();
                    clearFields();
                    JOptionPane.showMessageDialog(this, "Candidate successfully added and saved to database!");
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Candidate ID must be a whole number", "Input Error", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please fill in all candidate details first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnUpdate) {
            if (!manager.isAdmin()) return;
            int rowSelected = candidateTable.getSelectedRow();
            if (rowSelected != -1) {
                String Name = txtName.getText().trim();
                String Party = txtParty.getText().trim();

                if (!Name.isEmpty() && !Party.isEmpty()) {
                    try {
                        int id = Integer.parseInt(candidateModel.getValueAt(rowSelected, 0).toString());
                        if (manager.updateCandidate(id, Name, Party)) {
                            refreshAll();
                            clearFields();
                            JOptionPane.showMessageDialog(this, "Candidate info has been updated in the database");
                        } else {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Candidate no longer exists.", "Update Failed", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "Please enter the new Name and Party first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a candidate first before updating", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnDelete) {
            if (!manager.isAdmin()) return;
            int indexSelected = candidateTable.getSelectedRow();
            if (indexSelected != -1) {
                int confirm = JOptionPane.showConfirmDialog(this, "Delete the selected candidate?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        int id = Integer.parseInt(candidateModel.getValueAt(indexSelected, 0).toString());
                        if (manager.deleteCandidate(id)) {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Candidate has been deleted from the database");
                        } else {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Candidate no longer exists.", "Delete Failed", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Delete", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a candidate first before deleting", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnSearch) {
            String CID = txtCID.getText().trim();
            String Name = txtName.getText().trim();

            if (!CID.isEmpty() || !Name.isEmpty()) {
                try {
                    manager.loadDataFromDatabase();
                    ArrayList<Candidate> found = new ArrayList<>();
                    if (!CID.isEmpty()) {
                        Candidate c = manager.findCandidate(Integer.parseInt(CID));
                        if (c != null) found.add(c);
                    } else {
                        found = manager.searchCandidatesByName(Name);
                    }

                    if (!found.isEmpty()) {
                        showCandidates(found);
                        JOptionPane.showMessageDialog(this, found.size() + " match(es) found. Click Refresh / Show All to see every candidate.");
                    } else {
                        JOptionPane.showMessageDialog(this, "No matching candidate found!", "Input Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Candidate ID must be a whole number", "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Enter a Candidate ID or Name to search", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnRefresh) {
            refreshAll();
        }
    }
}
