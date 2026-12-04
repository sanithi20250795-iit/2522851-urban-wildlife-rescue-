package wildliferescue.model;

import wildliferescue.enums.Action;

import java.util.EnumSet;
import java.util.Set;

/** General organisation staff member (ID format STxxx): can report and view incidents. */
public class StaffMember extends Staff {
    private final String email;
    private final String phone;

    public StaffMember(String id, String name, String email, String phone) {
        super(id, name);
        this.email = email;
        this.phone = phone;
    }

    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    @Override public String getRole() { return "Staff Member"; }

    @Override public Set<Action> allowedActions() {
        return EnumSet.of(Action.REPORT_INCIDENT, Action.VIEW_INCIDENT);
    }
}
