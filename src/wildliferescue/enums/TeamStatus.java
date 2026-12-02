package wildliferescue.enums;

import wildliferescue.exception.InvalidDataException;

public enum TeamStatus {
    AVAILABLE("Available"),
    ASSIGNED("Assigned"),
    UNAVAILABLE("Unavailable");

    private final String displayName;

    private TeamStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public static TeamStatus fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String value = text.trim();

            for(TeamStatus status : values()) {
                if (status.name().equalsIgnoreCase(value) || status.displayName.equalsIgnoreCase(value)) {
                    return status;
                }
            }

            throw new InvalidDataException("Invalid team information: status '" + value + "' is not valid. Accepted: Available, Assigned, Unavailable.");
        } else {
            throw new InvalidDataException("Invalid team information: team status is missing.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
