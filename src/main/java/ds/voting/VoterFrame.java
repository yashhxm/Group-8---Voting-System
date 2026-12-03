package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Collection;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * @author Rudy Anonuevo
 */
public class VoterFrame extends JFrame implements ActionListener {
    private final VotingManager manager;
    private DefaultTableModel voterModel;
    private JTable voterTable;
    private JScrollPane voterScroll;
    private JTextField txtVID, txtName;
    private JPasswordField txtPassword;
    private JLabel lbHeader, lbVID, lbName, lbPassword, lbHint1, lbHint2, lbHint3;
    private JButton btnAdd, btnApprove, btnDelete, btnSearch, btnRefresh;

    VoterFrame(VotingManager manager) {
        this.manager = manager;
        String[] columns = {"Voter ID", "Name", "Registered", "Voted"};
        voterModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        setTitle("Manage Voters [Admin Only]");
        setSize(950, 420);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbHeader = new JLabel("Voter Information");
        lbHeader.setBounds(10, 5, 250, 30);
        add(lbHeader);

        lbVID = new JLabel("Voter ID:");
        lbVID.setBounds(10, 45, 100, 30);
        add(lbVID);

        txtVID = new JTextField();
        txtVID.setBounds(110, 45, 270, 30);
        add(txtVID);

        lbName = new JLabel("Name:");
        lbName.setBounds(10, 85, 100, 30);
        add(lbName);

        txtName = new JTextField();
        txtName.setBounds(110, 85, 270, 30);
        add(txtName);

        lbPassword = new JLabel("Password:");
        lbPassword.setBounds(10, 125, 100, 30);
        add(lbPassword);

        txtPassword = new JPasswordField();
        txtPassword.setBounds(110, 125, 270, 30);
        add(txtPassword);

        btnAdd = new JButton("ADD");
        btnAdd.setBounds(10, 175, 85, 30);
        add(btnAdd);

        btnApprove = new JButton("APPROVE");
        btnApprove.setBounds(105, 175, 85, 30);
        add(btnApprove);

        btnDelete = new JButton("DELETE");
        btnDelete.setBounds(200, 175, 85, 30);
        add(btnDelete);

        btnSearch = new JButton("SEARCH");
        btnSearch.setBounds(295, 175, 85, 30);
        add(btnSearch);

        btnRefresh = new JButton("Refresh / Show All");
        btnRefresh.setBounds(10, 220, 370, 30);
        add(btnRefresh);

        lbHint1 = new JLabel("ADD registers an approved voter. Self-registered voters are pending.");
        lbHint1.setBounds(10, 265, 385, 20);
        add(lbHint1);

        lbHint2 = new JLabel("Approve: select a pending row. Search by Voter ID or Name.");
        lbHint2.setBounds(10, 288, 385, 20);
        add(lbHint2);

        lbHint3 = new JLabel("Voters who already voted cannot be deleted.");
        lbHint3.setBounds(10, 311, 385, 20);
        add(lbHint3);

        voterTable = new JTable(voterModel);
        voterScroll = new JScrollPane(voterTable);
        voterScroll.setBounds(400, 10, 530, 360);
        add(voterScroll);

        btnAdd.addActionListener(this);
        btnApprove.addActionListener(this);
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
        showVoters(manager.getVoters());
    }

    private void showVoters(Collection<Voter> list) {
        voterModel.setRowCount(0);
        for (Voter v : list) {
            voterModel.addRow(new Object[]{v.getVoterId(), v.getName(), v.isRegistered() ? "Yes" : "Pending",
                manager.hasVoted(v.getVoterId()) ? "Yes" : "No"});
        }
    }

    private void clearFields() {
        txtVID.setText("");
        txtName.setText("");
        txtPassword.setText("");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!manager.isAdmin()) return;

        if (e.getSource() == btnAdd) {
            String VID = txtVID.getText().trim();
            String Name = txtName.getText().trim();
            String pass = new String(txtPassword.getPassword()).trim();

            if (!VID.isEmpty() && !Name.isEmpty() && !pass.isEmpty()) {
                try {
                    manager.addVoter(Integer.parseInt(VID), Name, pass);
                    refreshAll();
                    clearFields();
                    JOptionPane.showMessageDialog(this, "Voter successfully registered and saved to database!");
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Voter ID must be a whole number", "Input Error", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please fill in the Voter ID, Name and Password first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnApprove) {
            int rowSelected = voterTable.getSelectedRow();
            if (rowSelected != -1) {
                if (!"Pending".equals(voterModel.getValueAt(rowSelected, 2).toString())) {
                    JOptionPane.showMessageDialog(this, "This voter is already registered.", "Not Needed", JOptionPane.ERROR_MESSAGE);
                } else {
                    try {
                        int id = Integer.parseInt(voterModel.getValueAt(rowSelected, 0).toString());
                        if (manager.approveVoter(id)) {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Voter registration approved");
                        } else {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Voter no longer exists.", "Approve Failed", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a pending voter first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnDelete) {
            int indexSelected = voterTable.getSelectedRow();
            if (indexSelected != -1) {
                int confirm = JOptionPane.showConfirmDialog(this, "Delete the selected voter?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        int id = Integer.parseInt(voterModel.getValueAt(indexSelected, 0).toString());
                        if (manager.deleteVoter(id)) {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Voter has been deleted from the database");
                        } else {
                            refreshAll();
                            JOptionPane.showMessageDialog(this, "Voter no longer exists.", "Delete Failed", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Delete", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a voter first before deleting", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnSearch) {
            String VID = txtVID.getText().trim();
            String Name = txtName.getText().trim();

            if (!VID.isEmpty() || !Name.isEmpty()) {
                try {
                    manager.loadDataFromDatabase();
                    ArrayList<Voter> found = new ArrayList<>();
                    if (!VID.isEmpty()) {
                        Voter v = manager.findVoter(Integer.parseInt(VID)); // hash table lookup
                        if (v != null) found.add(v);
                    } else {
                        found = manager.searchVotersByName(Name);
                    }

                    if (!found.isEmpty()) {
                        showVoters(found);
                        JOptionPane.showMessageDialog(this, found.size() + " match(es) found. Click Refresh / Show All to see every voter.");
                    } else {
                        JOptionPane.showMessageDialog(this, "No matching voter found!", "Input Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Voter ID must be a whole number", "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Enter a Voter ID or Name to search", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            }
        } else if (e.getSource() == btnRefresh) {
            refreshAll();
        }
    }
}
