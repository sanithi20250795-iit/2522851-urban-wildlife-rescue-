package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.EnumSet;
import java.util.Set;

/** Coordinator (ID format RCxxx): has access to every use case. */
public class RescueCoordinator extends Staff {
    private final String email;
    private final String phone;

    public RescueCoordinator(String id, String name, String email, String phone) {
        super(id, name);
        this.email = email;
        this.phone = phone;
    }

    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    @Override public String getRole() { return "Rescue Coordinator"; }
    @Override public Set<Action> allowedActions() { return EnumSet.allOf(Action.class); }
}
