package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.EnumSet;
import java.util.Set;

/** Coordinator (ID format RCxxx): has access to every use case. */
public class RescueCoordinator extends Staff {
    private final String email;
    private final String phone;
    private final String passwordHash;   // null = no password set yet (older accounts)

    public RescueCoordinator(String id, String name, String email, String phone) {
        this(id, name, email, phone, null);
    }

    public RescueCoordinator(String id, String name, String email, String phone, String passwordHash) {
        super(id, name);
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    /** The salted hash of the password (never the password itself), or null if none is set. */
    public String getPasswordHash() { return passwordHash; }
    public boolean hasPassword() { return passwordHash != null && !passwordHash.isEmpty(); }
    @Override public String getRole() { return "Rescue Coordinator"; }
    @Override public Set<Action> allowedActions() { return EnumSet.allOf(Action.class); }
}
