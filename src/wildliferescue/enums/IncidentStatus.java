package wildliferescue.enums;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Life-cycle of a rescue incident. */
public enum IncidentStatus {
    REPORTED, PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    /** Statuses this status may legally move to. */
    public Set<IncidentStatus> nextStatuses() {
        switch (this) {
            case REPORTED:           return EnumSet.of(PENDING_ASSIGNMENT, ASSIGNED);
            case PENDING_ASSIGNMENT: return EnumSet.of(ASSIGNED);
            case ASSIGNED:           return EnumSet.of(IN_PROGRESS, COMPLETED);
            case IN_PROGRESS:        return EnumSet.of(COMPLETED);
            default:                 return EnumSet.noneOf(IncidentStatus.class);
        }
    }

    public boolean canMoveTo(IncidentStatus next) { return nextStatuses().contains(next); }
    /** True while the incident still needs a team. */
    public boolean isPending() { return this == REPORTED || this == PENDING_ASSIGNMENT; }
    /** True while a team is working on the incident. */
    public boolean isActive() { return this == ASSIGNED || this == IN_PROGRESS; }

    public static IncidentStatus fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_STATUS, "Status is required.");
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_'));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_STATUS, "Unknown incident status '" + text.trim() + "'.");
        }
    }
}
