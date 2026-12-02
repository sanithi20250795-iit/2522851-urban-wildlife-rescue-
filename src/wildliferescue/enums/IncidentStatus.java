package wildliferescue.enums;

import java.util.ArrayList;
import java.util.List;
import wildliferescue.exception.InvalidDataException;

public enum IncidentStatus {
    PENDING_ASSIGNMENT("Pending Assignment"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    private final String displayName;

    private IncidentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public boolean isCompleted() {
        return this == COMPLETED;
    }

    public boolean canTransitionTo(IncidentStatus next) {
        switch (this.ordinal()) {
            case 1 -> {
                return next == IN_PROGRESS || next == COMPLETED;
            }
            case 2 -> {
                return next == COMPLETED;
            }
            default -> {
                return false;
            }
        }
    }

    public List<IncidentStatus> getAllowedNextStatuses() {
        List<IncidentStatus> allowed = new ArrayList();

        for(IncidentStatus status : values()) {
            if (this.canTransitionTo(status)) {
                allowed.add(status);
            }
        }

        return allowed;
    }

    public static IncidentStatus fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String normalised = text.trim().toUpperCase().replace(' ', '_');

            for(IncidentStatus status : values()) {
                if (status.name().equals(normalised)) {
                    return status;
                }
            }

            throw new InvalidDataException("Invalid incident status '" + text.trim() + "'.");
        } else {
            throw new InvalidDataException("Incident status is missing.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
