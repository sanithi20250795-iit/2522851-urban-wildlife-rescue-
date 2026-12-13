package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.EnumSet;
import java.util.Set;

public class RescueCoordinator extends Staff {
    private final String email;
    private final String phone;
    private final String password;

    public RescueCoordinator(String id, String name, String email, String phone) {
        this(id, name, email, phone, null);
    }

    public RescueCoordinator(String id, String name, String email, String phone, String password) {
        super(id, name);
        this.email = email;
        this.phone = phone;
        this.password = password;
    }

    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    public String getPassword() { return password; }
    public boolean hasPassword() { return password != null && !password.isEmpty(); }
    @Override public String getRole() { return "Rescue Coordinator"; }
    @Override public Set<Action> allowedActions() { return EnumSet.allOf(Action.class); }
}
