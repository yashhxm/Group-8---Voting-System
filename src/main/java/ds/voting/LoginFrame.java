package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.*;

/**
 * @author Rudy Anonuevo
 */
public class LoginFrame extends JFrame implements ActionListener {
    private JTextField txtUser;
    private JPasswordField txtPassword;
    private JComboBox<String> cmbRole;
    private JButton btnLogin, btnRegister;
    private JLabel lbTitle, lbRole, lbUser, lbPass, lbNew;
    private RegisterFrame registerWindow;

    public LoginFrame() {
        setTitle("Login - Online Voting System");
        setSize(360, 350);
        setLayout(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        lbTitle = new JLabel("Online Voting System Login");
        lbTitle.setBounds(90, 15, 220, 30);
        add(lbTitle);

        lbRole = new JLabel("Login as:");
        lbRole.setBounds(30, 60, 100, 25);
        add(lbRole);

        cmbRole = new JComboBox<>(new String[]{"Voter", "Admin"});
        cmbRole.setBounds(160, 60, 160, 25);
        add(cmbRole);

        lbUser = new JLabel("Voter ID / Username:");
        lbUser.setBounds(30, 100, 130, 25);
        add(lbUser);

        txtUser = new JTextField();
        txtUser.setBounds(160, 100, 160, 25);
        add(txtUser);

        lbPass = new JLabel("Password:");
        lbPass.setBounds(30, 140, 100, 25);
        add(lbPass);

        txtPassword = new JPasswordField();
        txtPassword.setBounds(160, 140, 160, 25);
        add(txtPassword);

        btnLogin = new JButton("Login");
        btnLogin.setBounds(130, 185, 100, 30);
        add(btnLogin);

        lbNew = new JLabel("New voter? Submit your registration:");
        lbNew.setBounds(70, 235, 250, 25);
        add(lbNew);

        btnRegister = new JButton("Register");
        btnRegister.setBounds(130, 265, 100, 30);
        add(btnRegister);

        btnLogin.addActionListener(this);
        btnRegister.addActionListener(this);
        txtPassword.addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnRegister) {
            if (registerWindow == null || !registerWindow.isDisplayable()) {
                registerWindow = new RegisterFrame();
                registerWindow.setVisible(true);
            } else {
                registerWindow.toFront();
            }
            return;
        }

        String role = cmbRole.getSelectedItem().toString();
        String user = txtUser.getText().trim();
        String pass = new String(txtPassword.getPassword()).trim();

        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both ID/username and password.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            if ("Admin".equals(role)) {
                PreparedStatement pstmt = conn.prepareStatement("SELECT username FROM admins WHERE username = ? AND password = ?");
                pstmt.setString(1, user);
                pstmt.setString(2, pass);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    if (registerWindow != null) registerWindow.dispose();
                    this.dispose();
                    new DashboardFrame("Admin", 0, rs.getString("username")).setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid admin username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                int voterId = Integer.parseInt(user);
                PreparedStatement pstmt = conn.prepareStatement("SELECT name, registered FROM voters WHERE voter_id = ? AND password = ?");
                pstmt.setInt(1, voterId);
                pstmt.setString(2, pass);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    if (!rs.getBoolean("registered")) {
                        JOptionPane.showMessageDialog(this, "Your registration is still pending approval by the Admin.", "Not Approved Yet", JOptionPane.ERROR_MESSAGE);
                    } else {
                        if (registerWindow != null) registerWindow.dispose();
                        this.dispose();
                        new DashboardFrame("Voter", voterId, rs.getString("name")).setVisible(true);
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid Voter ID or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Voter ID must be a whole number.", "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
