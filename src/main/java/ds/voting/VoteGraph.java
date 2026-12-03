package ds.voting;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Graph (adjacency lists) with two kinds of nodes: voters and candidates.
 * An edge voter -> candidate means "this voter voted for this candidate".
 * The degree of a candidate node is that candidate's vote count.
 *
 * @author Rudy Anonuevo
 */
public class VoteGraph {
    private HashMap<Integer, ArrayList<Integer>> voterEdges;      // voterId -> candidates voted for
    private HashMap<Integer, ArrayList<Integer>> candidateEdges;  // candidateId -> voters who voted for it
    private int edgeCount;

    public VoteGraph() {
        voterEdges = new HashMap<>();
        candidateEdges = new HashMap<>();
        edgeCount = 0;
    }

    public void clear() {
        voterEdges.clear();
        candidateEdges.clear();
        edgeCount = 0;
    }

    public void addVoterNode(int voterId) {
        if (!voterEdges.containsKey(voterId)) {
            voterEdges.put(voterId, new ArrayList<>());
        }
    }

    public void addCandidateNode(int candidateId) {
        if (!candidateEdges.containsKey(candidateId)) {
            candidateEdges.put(candidateId, new ArrayList<>());
        }
    }

    public void addEdge(int voterId, int candidateId) {
        addVoterNode(voterId);
        addCandidateNode(candidateId);
        voterEdges.get(voterId).add(candidateId);
        candidateEdges.get(candidateId).add(voterId);
        edgeCount++;
    }

    public boolean hasVoted(int voterId) {
        ArrayList<Integer> edges = voterEdges.get(voterId);
        return edges != null && !edges.isEmpty();
    }

    public ArrayList<Integer> getCandidatesOf(int voterId) {
        ArrayList<Integer> edges = voterEdges.get(voterId);
        return edges == null ? new ArrayList<>() : edges;
    }

    public ArrayList<Integer> getVotersOf(int candidateId) {
        ArrayList<Integer> edges = candidateEdges.get(candidateId);
        return edges == null ? new ArrayList<>() : edges;
    }

    // Degree of a candidate node = number of votes received.
    public int getVoteCount(int candidateId) {
        return getVotersOf(candidateId).size();
    }

    public int getVoterNodeCount() { return voterEdges.size(); }
    public int getCandidateNodeCount() { return candidateEdges.size(); }
    public int getEdgeCount() { return edgeCount; }

    public int getVotedVoterCount() {
        int count = 0;
        for (ArrayList<Integer> edges : voterEdges.values()) {
            if (!edges.isEmpty()) count++;
        }
        return count;
    }
}
