package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.EnumSet;
import java.util.Set;

/**
 * A member of the public (actor "Reporter"). Also used as the stored reporter details of an incident.
 * A session actor created with the no-argument constructor is anonymous until it supplies its details.
 */
public class Reporter implements Actor {
    private final String name;
    private final String phone;
    private final String email;

    /** Anonymous reporter session (details are asked for each time they are needed). */
    public Reporter() { this("Member of the public", "", ""); }

    public Reporter(String name, String phone, String email) {
        this.name = name;
        this.phone = phone;
        this.email = email;
    }

    @Override public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    @Override public String getRole() { return "Reporter"; }
    @Override public Set<Action> allowedActions() { return EnumSet.of(Action.REPORT_INCIDENT, Action.VIEW_INCIDENT); }

    /** True if the same person (name ignoring case, same phone and email ignoring case). */
    public boolean matches(String otherName, String otherPhone, String otherEmail) {
        return name.equalsIgnoreCase(otherName) && phone.equals(otherPhone) && email.equalsIgnoreCase(otherEmail);
    }

    @Override public String toString() { return name + " (phone " + phone + ", " + email + ")"; }
}
