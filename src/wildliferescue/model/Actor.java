package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.Set;

    // Defines actions available to a system actor.
public interface Actor {
    String getName();
    String getRole();

    Set<Action> allowedActions();

    default boolean canPerform(Action action) { return allowedActions().contains(action); }
}
