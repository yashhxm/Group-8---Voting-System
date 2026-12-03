package ds.voting;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.*;

public class DashboardFrame extends JFrame implements ActionListener {
    private JButton btnElection, btnCandidates, btnVoters, btnVote, btnResults, btnLogout;
    private JLabel lblWelcome, lblInfo;
    private final VotingManager manager;
    private ElectionFrame electionWindow;
    private CandidateFrame candidateWindow;
    private VoterFrame voterWindow;
    private VoteFrame voteWindow;
    private ResultFrame resultWindow;

    public DashboardFrame(String role, int userId, String name) {
        manager = new VotingManager(role, userId, name);
        boolean admin = manager.isAdmin();

        setTitle(admin ? "Admin Dashboard" : "Voter Dashboard");
        setSize(400, admin ? 370 : 270);
        setLayout(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        lblWelcome = new JLabel(admin ? "Welcome, Administrator " + name + "!"
                                      : "Welcome, " + name + " (Voter ID " + userId + ")!");
        lblWelcome.setBounds(50, 20, 320, 25);
        add(lblWelcome);

        lblInfo = new JLabel(admin ? "Election control, candidates, voters and results"
                                   : "Cast your vote and view the results");
        lblInfo.setBounds(50, 45, 320, 25);
        add(lblInfo);

        btnElection = new JButton("Election Control");
        btnElection.setBounds(100, 85, 200, 35);
        add(btnElection);

        btnCandidates = new JButton("Manage Candidates");
        btnCandidates.setBounds(100, 130, 200, 35);
        add(btnCandidates);

        btnVoters = new JButton("Manage Voters");
        btnVoters.setBounds(100, 175, 200, 35);
        add(btnVoters);

        btnVote = new JButton("Cast My Vote");
        btnVote.setBounds(100, 85, 200, 35);
        add(btnVote);

        btnResults = new JButton(admin ? "Results & Analytics" : "View Results");
        btnResults.setBounds(100, admin ? 220 : 130, 200, 35);
        add(btnResults);

        btnLogout = new JButton("Logout");
        btnLogout.setBounds(100, admin ? 265 : 175, 200, 35);
        add(btnLogout);

        if (admin) {
            btnVote.setVisible(false);
        } else {
            btnElection.setVisible(false);
            btnCandidates.setVisible(false);
            btnVoters.setVisible(false);
        }

        btnElection.addActionListener(this);
        btnCandidates.addActionListener(this);
        btnVoters.addActionListener(this);
        btnVote.addActionListener(this);
        btnResults.addActionListener(this);
        btnLogout.addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnElection) {
            if (!manager.isAdmin()) return;
            if (electionWindow == null || !electionWindow.isDisplayable()) {
                electionWindow = new ElectionFrame(manager);
                electionWindow.setVisible(true);
            } else {
                electionWindow.toFront();
            }
        } else if (e.getSource() == btnCandidates) {
            if (!manager.isAdmin()) return;
            if (candidateWindow == null || !candidateWindow.isDisplayable()) {
                candidateWindow = new CandidateFrame(manager);
                candidateWindow.setVisible(true);
            } else {
                candidateWindow.toFront();
            }
        } else if (e.getSource() == btnVoters) {
            if (!manager.isAdmin()) return;
            if (voterWindow == null || !voterWindow.isDisplayable()) {
                voterWindow = new VoterFrame(manager);
                voterWindow.setVisible(true);
            } else {
                voterWindow.toFront();
            }
        } else if (e.getSource() == btnVote) {
            if (!manager.isVoter()) return;
            if (voteWindow == null || !voteWindow.isDisplayable()) {
                voteWindow = new VoteFrame(manager);
                voteWindow.setVisible(true);
            } else {
                voteWindow.toFront();
            }
        } else if (e.getSource() == btnResults) {
            if (resultWindow == null || !resultWindow.isDisplayable()) {
                resultWindow = new ResultFrame(manager);
                resultWindow.setVisible(true);
            } else {
                resultWindow.toFront();
            }
        } else if (e.getSource() == btnLogout) {
            JFrame[] windows = {electionWindow, candidateWindow, voterWindow, voteWindow, resultWindow};
            for (JFrame w : windows) {
                if (w != null) w.dispose();
            }
            this.dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
