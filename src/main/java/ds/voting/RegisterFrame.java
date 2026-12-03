package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

/**
 * @author Rudy Anonuevo
 */
public class RegisterFrame extends JFrame implements ActionListener {
    private JTextField txtVoterId, txtName;
    private JPasswordField txtPassword, txtConfirm;
    private JLabel lbVoterId, lbName, lbPassword, lbConfirm, lbNote;
    private JButton btnRegister, btnClose;

    RegisterFrame() {
        setTitle("Voter Registration");
        setSize(400, 340);
        setLayout(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        lbVoterId = new JLabel("Voter ID:");
        lbVoterId.setBounds(20, 20, 120, 30);
        add(lbVoterId);

        txtVoterId = new JTextField();
        txtVoterId.setBounds(150, 20, 200, 30);
        add(txtVoterId);

        lbName = new JLabel("Full Name:");
        lbName.setBounds(20, 60, 120, 30);
        add(lbName);

        txtName = new JTextField();
        txtName.setBounds(150, 60, 200, 30);
        add(txtName);

        lbPassword = new JLabel("Password:");
        lbPassword.setBounds(20, 100, 120, 30);
        add(lbPassword);

        txtPassword = new JPasswordField();
        txtPassword.setBounds(150, 100, 200, 30);
        add(txtPassword);

        lbConfirm = new JLabel("Confirm Password:");
        lbConfirm.setBounds(20, 140, 120, 30);
        add(lbConfirm);

        txtConfirm = new JPasswordField();
        txtConfirm.setBounds(150, 140, 200, 30);
        add(txtConfirm);

        lbNote = new JLabel("The Admin must approve your registration before you can vote.");
        lbNote.setBounds(20, 185, 360, 25);
        add(lbNote);

        btnRegister = new JButton("Register");
        btnRegister.setBounds(70, 230, 110, 30);
        add(btnRegister);

        btnClose = new JButton("Close");
        btnClose.setBounds(200, 230, 110, 30);
        add(btnClose);

        btnRegister.addActionListener(this);
        btnClose.addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnClose) {
            this.dispose();
        } else if (e.getSource() == btnRegister) {
            String ID = txtVoterId.getText().trim();
            String Name = txtName.getText().trim();
            String pass = new String(txtPassword.getPassword()).trim();
            String confirm = new String(txtConfirm.getPassword()).trim();

            if (ID.isEmpty() || Name.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in all fields first", "ERROR Message", JOptionPane.ERROR_MESSAGE);
            } else if (!pass.equals(confirm)) {
                JOptionPane.showMessageDialog(this, "Passwords do not match", "Input Error", JOptionPane.ERROR_MESSAGE);
            } else {
                try {
                    VotingManager.submitRegistration(Integer.parseInt(ID), Name, pass);
                    JOptionPane.showMessageDialog(this, "Registration submitted! You can log in once the Admin approves it.");
                    this.dispose();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Voter ID must be a whole number", "Input Error", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }
}
