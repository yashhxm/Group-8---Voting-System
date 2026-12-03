package ds.voting;

/**
 * @author Justin Marfil
 */
public class Voter {
    private int voterId;
    private String name;
    private boolean registered;

    public Voter(int voterId, String name, boolean registered) {
        this.voterId = voterId;
        this.name = name;
        this.registered = registered;
    }

    public int getVoterId() { return voterId; }
    public String getName() { return name; }
    public boolean isRegistered() { return registered; }

    public void setName(String name) { this.name = name; }
    public void setRegistered(boolean registered) { this.registered = registered; }
}
