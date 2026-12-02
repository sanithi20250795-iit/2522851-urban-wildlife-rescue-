package wildliferescue.enums;

import wildliferescue.exception.InvalidDataException;

public enum PriorityLevel {
    CRITICAL("Critical"),
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    private final String displayName;

    private PriorityLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public static PriorityLevel fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String value = text.trim();

            for(PriorityLevel level : values()) {
                if (level.name().equalsIgnoreCase(value) || level.displayName.equalsIgnoreCase(value)) {
                    return level;
                }
            }

            throw new InvalidDataException("Invalid priority information: unknown priority level '" + value + "'.");
        } else {
            throw new InvalidDataException("Invalid priority information: priority level is missing.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
