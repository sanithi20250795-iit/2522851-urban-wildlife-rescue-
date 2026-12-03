package wildliferescue.model;

import wildliferescue.enums.Action;
import java.util.Set;

/** Anything that interacts with the system (matches the actors of the use case diagram). */
public interface Actor {
    String getName();
    String getRole();
    /** The use cases this actor may perform. */
    Set<Action> allowedActions();

    default boolean canPerform(Action action) { return allowedActions().contains(action); }
}
