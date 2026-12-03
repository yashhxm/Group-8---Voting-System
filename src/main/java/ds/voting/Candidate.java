package ds.voting;

/**
 * @author Rudy Anonuevo
 */
public class Candidate {
    private int candidateId;
    private String name;
    private String party;
    private int voteCount; // filled from the vote graph after loading

    public Candidate(int candidateId, String name, String party) {
        this.candidateId = candidateId;
        this.name = name;
        this.party = party;
        this.voteCount = 0;
    }

    public int getCandidateId() { return candidateId; }
    public String getName() { return name; }
    public String getParty() { return party; }
    public int getVoteCount() { return voteCount; }

    public void setName(String name) { this.name = name; }
    public void setParty(String party) { this.party = party; }
    public void setVoteCount(int voteCount) { this.voteCount = voteCount; }
}
