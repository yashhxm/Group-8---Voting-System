package ds.voting;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * Hash table (voterId -> Voter) for quick voter registration checks and verification.
 *
 * @author Justin Marfil
 */
public class VoterRegistry {
    private HashMap<Integer, Voter> table;

    public VoterRegistry() {
        table = new LinkedHashMap<>(); // a HashMap that keeps the ORDER BY voter_id order
    }

    public void clear() {
        table.clear();
    }

    public void register(Voter voter) {
        table.put(voter.getVoterId(), voter);
    }

    public boolean contains(int voterId) {
        return table.containsKey(voterId);
    }

    public Voter get(int voterId) {
        return table.get(voterId);
    }

    // Verification: returns the voter only if the ID exists AND the registration is approved.
    public Voter verify(int voterId) {
        Voter v = table.get(voterId);
        if (v != null && v.isRegistered()) return v;
        return null;
    }

    public Collection<Voter> values() {
        return table.values();
    }

    public int size() {
        return table.size();
    }
}
