package ds.voting;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * Manages the election for ONE logged-in user (Admin or Voter).
 * Data structures: hash table (VoterRegistry), graph (VoteGraph), merge sort (candidate listings),
 * insertion sort (votes by party).
 *
 * @author Rudy Anonuevo
 */
public class VotingManager {

    public static final String STATUS_NOT_STARTED = "Not Started";
    public static final String STATUS_OPEN = "Open";
    public static final String STATUS_CLOSED = "Closed";

    public static final int SORT_VOTES_DESC = 1;
    public static final int SORT_NAME = 2;
    public static final int SORT_PARTY = 3;
    public static final int SORT_ID = 4;

    private final String role;
    private final int userId;
    private final String userName;
    private String electionTitle;
    private String electionStatus;
    private ArrayList<Candidate> candidateList;
    private ArrayList<Vote> voteList;
    private VoterRegistry registry;
    private VoteGraph graph;

    public VotingManager(String role, int userId, String userName) {
        this.role = role;
        this.userId = userId;
        this.userName = userName;
        electionTitle = "Online Election";
        electionStatus = STATUS_NOT_STARTED;
        candidateList = new ArrayList<>();
        voteList = new ArrayList<>();
        registry = new VoterRegistry();
        graph = new VoteGraph();
    }

    // ---------------------------------------------------------------- ROLE / GETTERS

    public boolean isAdmin() {
        return "Admin".equalsIgnoreCase(role);
    }

    public boolean isVoter() {
        return "Voter".equalsIgnoreCase(role);
    }

    private void requireAdmin() {
        if (!isAdmin()) throw new IllegalStateException("Admin access is required for this action.");
    }

    private void requireVoter() {
        if (!isVoter()) throw new IllegalStateException("Only a registered voter can do this.");
    }

    public int getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getElectionTitle() { return electionTitle; }
    public String getElectionStatus() { return electionStatus; }
    public ArrayList<Candidate> getCandidates() { return candidateList; }
    public ArrayList<Vote> getVotes() { return voteList; }
    public VoterRegistry getRegistry() { return registry; }
    public VoteGraph getGraph() { return graph; }
    public Collection<Voter> getVoters() { return registry.values(); }

    public Voter findVoter(int voterId) {
        return registry.get(voterId); // hash table lookup
    }

    public boolean hasVoted(int voterId) {
        return graph.hasVoted(voterId); // graph lookup
    }

    public int getVotesCast() {
        return graph.getEdgeCount();
    }

    public int getRegisteredCount() {
        int count = 0;
        for (Voter v : registry.values()) {
            if (v.isRegistered()) count++;
        }
        return count;
    }

    public int getPendingCount() {
        return registry.size() - getRegisteredCount();
    }

    public boolean canViewResults() {
        return isAdmin() || STATUS_CLOSED.equals(electionStatus);
    }

    public Candidate findCandidate(int candidateId) {
        for (Candidate c : candidateList) {
            if (c.getCandidateId() == candidateId) return c;
        }
        return null;
    }

    // The candidate the logged-in voter voted for (found through the graph), or null.
    public Candidate getMyVote() {
        ArrayList<Integer> chosen = graph.getCandidatesOf(userId);
        if (chosen.isEmpty()) return null;
        return findCandidate(chosen.get(0));
    }

    // ---------------------------------------------------------------- LOAD

    void applyElection(String title, String status) {
        electionTitle = title;
        electionStatus = status;
    }

    // Rebuilds the graph and the candidate vote counts from the lists in memory.
    public void buildGraph() {
        graph.clear();
        for (Candidate c : candidateList) {
            graph.addCandidateNode(c.getCandidateId());
        }
        for (Voter v : registry.values()) {
            if (v.isRegistered()) graph.addVoterNode(v.getVoterId());
        }
        for (Vote v : voteList) {
            graph.addEdge(v.getVoterId(), v.getCandidateId());
        }
        for (Candidate c : candidateList) {
            c.setVoteCount(graph.getVoteCount(c.getCandidateId()));
        }
    }

    public String loadDataFromDatabase() {
        candidateList.clear();
        voteList.clear();
        registry.clear();
        applyElection("Online Election", STATUS_NOT_STARTED);

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement pstmt = conn.prepareStatement("SELECT title, status FROM election_settings WHERE setting_id = 1");
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    applyElection(rs.getString("title"), rs.getString("status"));
                }
            }

            try (PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM candidates ORDER BY candidate_id");
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    candidateList.add(new Candidate(rs.getInt("candidate_id"), rs.getString("name"), rs.getString("party")));
                }
            }

            String voterSql = isAdmin() ? "SELECT * FROM voters ORDER BY voter_id"
                                        : "SELECT * FROM voters WHERE voter_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(voterSql)) {
                if (!isAdmin()) pstmt.setInt(1, userId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        registry.register(new Voter(rs.getInt("voter_id"), rs.getString("name"), rs.getBoolean("registered")));
                    }
                }
            }

            // Ballot secrecy: a voter's session only loads ALL votes once the election is closed.
            boolean allVotes = isAdmin() || STATUS_CLOSED.equals(electionStatus);
            String voteSql = allVotes ? "SELECT * FROM votes ORDER BY vote_id"
                                      : "SELECT * FROM votes WHERE voter_id = ? ORDER BY vote_id";
            try (PreparedStatement pstmt = conn.prepareStatement(voteSql)) {
                if (!allVotes) pstmt.setInt(1, userId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        String time = rs.getString("vote_time");
                        if (time != null && time.length() > 19) time = time.substring(0, 19);
                        voteList.add(new Vote(rs.getInt("vote_id"), rs.getInt("voter_id"), rs.getInt("candidate_id"), time));
                    }
                }
            }
        } catch (SQLException e) {
            return "Database Load Error: " + e.getMessage();
        }

        buildGraph();
        return null;
    }

    // ---------------------------------------------------------------- ELECTION CONTROL (ADMIN)

    private String fetchStatus() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT status FROM election_settings WHERE setting_id = 1");
             ResultSet rs = pstmt.executeQuery()) {
            return rs.next() ? rs.getString("status") : STATUS_NOT_STARTED;
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage());
        }
    }

    private void saveElection(String title, String status) {
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("INSERT INTO election_settings (setting_id, title, status) VALUES (1, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE title = ?, status = ?");
            pstmt.setString(1, title);
            pstmt.setString(2, status);
            pstmt.setString(3, title);
            pstmt.setString(4, status);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database error saving election: " + e.getMessage());
        }
    }

    private void requireNotStarted() {
        if (!STATUS_NOT_STARTED.equals(fetchStatus())) {
            throw new IllegalStateException("Candidates can only be changed while the election is 'Not Started'.");
        }
    }

    public void setElectionTitle(String title) {
        requireAdmin();
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Election title cannot be empty.");
        }
        requireNotStarted();
        saveElection(title.trim(), STATUS_NOT_STARTED);
        loadDataFromDatabase();
    }

    public void startElection() {
        requireAdmin();
        loadDataFromDatabase();
        if (!STATUS_NOT_STARTED.equals(electionStatus)) {
            throw new IllegalStateException("The election has already been started.");
        }
        if (candidateList.size() < 2) {
            throw new IllegalStateException("Add at least 2 candidates before starting the election.");
        }
        saveElection(electionTitle, STATUS_OPEN);
        loadDataFromDatabase();
    }

    public void closeElection() {
        requireAdmin();
        loadDataFromDatabase();
        if (!STATUS_OPEN.equals(electionStatus)) {
            throw new IllegalStateException("Only an open election can be closed.");
        }
        saveElection(electionTitle, STATUS_CLOSED);
        loadDataFromDatabase();
    }

    // Clears every vote and returns the election to 'Not Started'. Voters and candidates are kept.
    public void resetElection() {
        requireAdmin();
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                PreparedStatement del = conn.prepareStatement("DELETE FROM votes");
                del.executeUpdate();
                PreparedStatement upd = conn.prepareStatement("INSERT INTO election_settings (setting_id, title, status) VALUES (1, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE status = ?");
                upd.setString(1, electionTitle);
                upd.setString(2, STATUS_NOT_STARTED);
                upd.setString(3, STATUS_NOT_STARTED);
                upd.executeUpdate();
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error resetting election: " + e.getMessage());
        }
        loadDataFromDatabase();
    }

    // ---------------------------------------------------------------- CANDIDATES (ADMIN)

    private void validateCandidate(int id, String name, String party) {
        if (id <= 0) {
            throw new IllegalArgumentException("Candidate ID must be greater than zero.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Candidate name cannot be empty.");
        }
        if (party == null || party.trim().isEmpty()) {
            throw new IllegalArgumentException("Party cannot be empty (use 'Independent' if none).");
        }
    }

    public void addCandidate(int id, String name, String party) {
        requireAdmin();
        requireNotStarted();
        validateCandidate(id, name, party);

        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("INSERT INTO candidates (candidate_id, name, party) VALUES (?, ?, ?)");
            pstmt.setInt(1, id);
            pstmt.setString(2, name);
            pstmt.setString(3, party);
            pstmt.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Candidate ID " + id + " already exists.");
        } catch (SQLException e) {
            throw new RuntimeException("Database error during insert: " + e.getMessage());
        }
        loadDataFromDatabase();
    }

    public boolean updateCandidate(int id, String name, String party) {
        requireAdmin();
        requireNotStarted();
        validateCandidate(id, name, party);
        int affected;

        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("UPDATE candidates SET name = ?, party = ? WHERE candidate_id = ?");
            pstmt.setString(1, name);
            pstmt.setString(2, party);
            pstmt.setInt(3, id);
            affected = pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database update error: " + e.getMessage());
        }
        loadDataFromDatabase();
        return affected > 0;
    }

    public boolean deleteCandidate(int id) {
        requireAdmin();
        requireNotStarted();
        int affected;

        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("DELETE FROM candidates WHERE candidate_id = ?");
            pstmt.setInt(1, id);
            affected = pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database delete error: " + e.getMessage());
        }
        loadDataFromDatabase();
        return affected > 0;
    }

    public ArrayList<Candidate> searchCandidatesByName(String text) {
        ArrayList<Candidate> result = new ArrayList<>();
        String key = text.trim().toLowerCase();
        for (Candidate c : candidateList) {
            if (c.getName().toLowerCase().contains(key)) result.add(c);
        }
        return result;
    }

    // ---------------------------------------------------------------- VOTERS

    private static void validateVoter(int id, String name, String password) {
        if (id <= 0) {
            throw new IllegalArgumentException("Voter ID must be greater than zero.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Voter name cannot be empty.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
    }

    private static void insertVoter(int id, String name, String password, boolean registered) {
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("INSERT INTO voters (voter_id, name, password, registered) VALUES (?, ?, ?, ?)");
            pstmt.setInt(1, id);
            pstmt.setString(2, name.trim());
            pstmt.setString(3, password);
            pstmt.setBoolean(4, registered);
            pstmt.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Voter ID " + id + " is already registered.");
        } catch (SQLException e) {
            throw new RuntimeException("Database error registering voter: " + e.getMessage());
        }
    }

    // Static so the Register screen can use it before anyone is logged in. The Admin must approve it.
    public static void submitRegistration(int id, String name, String password) {
        validateVoter(id, name, password);
        insertVoter(id, name, password, false);
    }

    // Admin registers a voter directly (already approved).
    public void addVoter(int id, String name, String password) {
        requireAdmin();
        validateVoter(id, name, password);
        if (registry.contains(id)) { // quick hash table check before touching the database
            throw new IllegalArgumentException("Voter ID " + id + " is already registered.");
        }
        insertVoter(id, name, password, true);
        loadDataFromDatabase();
    }

    public boolean approveVoter(int id) {
        requireAdmin();
        int affected;
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement pstmt = conn.prepareStatement("UPDATE voters SET registered = TRUE WHERE voter_id = ?");
            pstmt.setInt(1, id);
            affected = pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database error approving voter: " + e.getMessage());
        }
        loadDataFromDatabase();
        return affected > 0;
    }

    public boolean deleteVoter(int id) {
        requireAdmin();
        int affected;
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM votes WHERE voter_id = ?");
            check.setInt(1, id);
            ResultSet rs = check.executeQuery();
            rs.next();
            if (rs.getInt(1) > 0) {
                throw new IllegalArgumentException("Cannot delete this voter because they have already voted.");
            }

            PreparedStatement pstmt = conn.prepareStatement("DELETE FROM voters WHERE voter_id = ?");
            pstmt.setInt(1, id);
            affected = pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Database error deleting voter: " + e.getMessage());
        }
        loadDataFromDatabase();
        return affected > 0;
    }

    public ArrayList<Voter> searchVotersByName(String text) {
        ArrayList<Voter> result = new ArrayList<>();
        String key = text.trim().toLowerCase();
        for (Voter v : registry.values()) {
            if (v.getName().toLowerCase().contains(key)) result.add(v);
        }
        return result;
    }

    // ---------------------------------------------------------------- VOTING

    public void castVote(int candidateId) {
        requireVoter();

        // Quick checks with the hash table and the graph.
        Voter me = registry.verify(userId);
        if (me == null) {
            throw new IllegalStateException("Your voter registration has not been approved.");
        }
        if (graph.hasVoted(userId)) {
            throw new IllegalStateException("You have already voted. Each voter can vote only once.");
        }

        // The database is the final authority.
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement es = conn.prepareStatement("SELECT status FROM election_settings WHERE setting_id = 1");
            ResultSet rs = es.executeQuery();
            if (!rs.next() || !STATUS_OPEN.equals(rs.getString("status"))) {
                throw new IllegalStateException("Voting is not open right now.");
            }

            PreparedStatement vs = conn.prepareStatement("SELECT registered FROM voters WHERE voter_id = ?");
            vs.setInt(1, userId);
            ResultSet rv = vs.executeQuery();
            if (!rv.next() || !rv.getBoolean("registered")) {
                throw new IllegalStateException("Your voter registration has not been approved.");
            }

            PreparedStatement cs = conn.prepareStatement("SELECT candidate_id FROM candidates WHERE candidate_id = ?");
            cs.setInt(1, candidateId);
            ResultSet rc = cs.executeQuery();
            if (!rc.next()) {
                throw new IllegalArgumentException("That candidate no longer exists. Please refresh.");
            }

            PreparedStatement ins = conn.prepareStatement("INSERT INTO votes (voter_id, candidate_id) VALUES (?, ?)");
            ins.setInt(1, userId);
            ins.setInt(2, candidateId);
            ins.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("You have already voted. Each voter can vote only once.");
        } catch (SQLException e) {
            throw new RuntimeException("Database error while voting: " + e.getMessage());
        }
        loadDataFromDatabase();
    }

    // ---------------------------------------------------------------- SORTING

    private int compare(Candidate a, Candidate b, int mode) {
        switch (mode) {
            case SORT_VOTES_DESC:
                if (a.getVoteCount() != b.getVoteCount()) {
                    return Integer.compare(b.getVoteCount(), a.getVoteCount());
                }
                return a.getName().compareToIgnoreCase(b.getName());
            case SORT_NAME:
                return a.getName().compareToIgnoreCase(b.getName());
            case SORT_PARTY:
                int byParty = a.getParty().compareToIgnoreCase(b.getParty());
                return byParty != 0 ? byParty : a.getName().compareToIgnoreCase(b.getName());
            default:
                return Integer.compare(a.getCandidateId(), b.getCandidateId());
        }
    }

    private ArrayList<Candidate> mergeSort(ArrayList<Candidate> list, int mode) {
        if (list.size() <= 1) return list;

        int mid = list.size() / 2;
        ArrayList<Candidate> left = mergeSort(new ArrayList<>(list.subList(0, mid)), mode);
        ArrayList<Candidate> right = mergeSort(new ArrayList<>(list.subList(mid, list.size())), mode);

        ArrayList<Candidate> merged = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            if (compare(left.get(i), right.get(j), mode) <= 0) {
                merged.add(left.get(i++));
            } else {
                merged.add(right.get(j++));
            }
        }
        while (i < left.size()) merged.add(left.get(i++));
        while (j < right.size()) merged.add(right.get(j++));
        return merged;
    }

    // Candidate listing without vote counts being shown (used by the ballot screen).
    public ArrayList<Candidate> getCandidates(int sortMode) {
        return mergeSort(new ArrayList<>(candidateList), sortMode);
    }

    // Ranked listing for results. Voters may only see it after the election is closed.
    public ArrayList<Candidate> getRankedCandidates(int sortMode) {
        if (!canViewResults()) {
            throw new IllegalStateException("Results will be available once the election is closed.");
        }
        return mergeSort(new ArrayList<>(candidateList), sortMode);
    }

    // ---------------------------------------------------------------- RESULTS / ANALYTICS

    public String generateResultSummary() {
        if (!canViewResults()) {
            return "Results will be available once the election is closed by the Admin.";
        }
        int total = graph.getEdgeCount();
        if (total == 0 || candidateList.isEmpty()) {
            return "No votes were cast.";
        }
        ArrayList<Candidate> ranked = mergeSort(new ArrayList<>(candidateList), SORT_VOTES_DESC);
        int top = ranked.get(0).getVoteCount();

        ArrayList<Candidate> leaders = new ArrayList<>();
        for (Candidate c : ranked) {
            if (c.getVoteCount() == top) leaders.add(c);
        }

        String label = STATUS_CLOSED.equals(electionStatus) ? "WINNER" : "LEADING (not final)";
        if (leaders.size() == 1) {
            Candidate w = leaders.get(0);
            return label + ": " + w.getName() + " (" + w.getParty() + ") with " + top + " vote(s), "
                    + String.format("%.1f", top * 100.0 / total) + "% of " + total + " vote(s) cast.";
        }
        StringBuilder sb = new StringBuilder(STATUS_CLOSED.equals(electionStatus) ? "TIE" : "TIED (not final)");
        sb.append(" between ");
        for (int i = 0; i < leaders.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(leaders.get(i).getName());
        }
        sb.append(" with ").append(top).append(" vote(s) each.");
        return sb.toString();
    }

    // Insertion sort on parallel lists: party with the most votes first.
    private void insertionSortParties(ArrayList<String> names, ArrayList<Integer> counts) {
        for (int i = 1; i < counts.size(); i++) {
            int keyCount = counts.get(i);
            String keyName = names.get(i);
            int j = i - 1;
            while (j >= 0 && counts.get(j) < keyCount) {
                counts.set(j + 1, counts.get(j));
                names.set(j + 1, names.get(j));
                j--;
            }
            counts.set(j + 1, keyCount);
            names.set(j + 1, keyName);
        }
    }

    private String fit(String text, int width) {
        if (text == null) return "";
        return text.length() <= width ? text : text.substring(0, width - 1) + "~";
    }

    public String generateAnalytics() {
        requireAdmin();
        int registered = getRegisteredCount();
        int votesCast = graph.getEdgeCount();

        StringBuilder sb = new StringBuilder("=== ELECTION ANALYTICS ===\n\n");
        sb.append("Election : ").append(electionTitle).append("\n");
        sb.append("Status   : ").append(STATUS_OPEN.equals(electionStatus)
                ? "OPEN - results are LIVE and not final" : electionStatus.toUpperCase()).append("\n\n");

        sb.append("-- Turnout --\n");
        sb.append("Registered voters : ").append(registered).append("\n");
        sb.append("Pending approval  : ").append(getPendingCount()).append("\n");
        sb.append("Votes cast        : ").append(votesCast).append("\n");
        sb.append("Did not vote      : ").append(Math.max(0, registered - votesCast)).append("\n");
        sb.append("Turnout           : ").append(registered == 0 ? "0.0" : String.format("%.1f", votesCast * 100.0 / registered)).append("%\n\n");

        sb.append("-- Result --\n").append(generateResultSummary()).append("\n\n");

        sb.append("-- Candidate Ranking --\n");
        sb.append(String.format("%-5s %-24s %-20s %6s %8s\n", "Rank", "Candidate", "Party", "Votes", "Share"));
        ArrayList<Candidate> ranked = mergeSort(new ArrayList<>(candidateList), SORT_VOTES_DESC);
        int rank = 1;
        for (int i = 0; i < ranked.size(); i++) {
            Candidate c = ranked.get(i);
            if (i > 0 && c.getVoteCount() != ranked.get(i - 1).getVoteCount()) rank = i + 1;
            sb.append(String.format("%-5d %-24s %-20s %6d %7.1f%%\n", rank, fit(c.getName(), 24), fit(c.getParty(), 20),
                    c.getVoteCount(), votesCast == 0 ? 0.0 : c.getVoteCount() * 100.0 / votesCast));
        }

        TreeMap<String, Integer> byParty = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Candidate c : candidateList) {
            String party = c.getParty().trim();
            Integer current = byParty.get(party);
            byParty.put(party, (current == null ? 0 : current) + c.getVoteCount());
        }
        ArrayList<String> partyNames = new ArrayList<>();
        ArrayList<Integer> partyCounts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : byParty.entrySet()) {
            partyNames.add(entry.getKey());
            partyCounts.add(entry.getValue());
        }
        insertionSortParties(partyNames, partyCounts);
        sb.append("\n-- Votes by Party --\n");
        for (int i = 0; i < partyNames.size(); i++) {
            sb.append(String.format("%-28s %6d vote(s)\n", fit(partyNames.get(i), 28), partyCounts.get(i)));
        }

        sb.append("\n-- Voter-Candidate Graph --\n");
        sb.append("Voter nodes     : ").append(graph.getVoterNodeCount()).append("\n");
        sb.append("Candidate nodes : ").append(graph.getCandidateNodeCount()).append("\n");
        sb.append("Edges (votes)   : ").append(graph.getEdgeCount()).append("\n");
        sb.append("Voters connected to a candidate: ").append(graph.getVotedVoterCount()).append("\n");
        sb.append("(Individual vote choices are never displayed, to protect ballot secrecy.)\n");

        sb.append("\n-- Voting Activity --\n");
        if (voteList.isEmpty()) {
            sb.append("No votes have been recorded yet.\n");
        } else {
            sb.append("First vote : ").append(voteList.get(0).getTimestamp()).append("\n");
            sb.append("Latest vote: ").append(voteList.get(voteList.size() - 1).getTimestamp()).append("\n");
        }
        return sb.toString();
    }
}
