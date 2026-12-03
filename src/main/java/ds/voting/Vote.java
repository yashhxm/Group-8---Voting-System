package ds.voting;

/**
 * @author Rudy Anonuevo
 */
public class Vote {
    private int voteId;
    private int voterId;
    private int candidateId;
    private String timestamp;

    public Vote(int voteId, int voterId, int candidateId, String timestamp) {
        this.voteId = voteId;
        this.voterId = voterId;
        this.candidateId = candidateId;
        this.timestamp = timestamp;
    }

    public int getVoteId() { return voteId; }
    public int getVoterId() { return voterId; }
    public int getCandidateId() { return candidateId; }
    public String getTimestamp() { return timestamp; }
}
