package wildliferescue.enums;

import wildliferescue.exception.InvalidDataException;

public enum AnimalCondition {
    INJURED("Injured", 40),
    TRAPPED("Trapped", 30),
    ABANDONED("Abandoned", 20),
    DISPLACED("Displaced", 10);

    private final String displayName;
    private final int severityWeight;

    private AnimalCondition(String displayName, int severityWeight) {
        this.displayName = displayName;
        this.severityWeight = severityWeight;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public int getSeverityWeight() {
        return this.severityWeight;
    }

    public static AnimalCondition fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String value = text.trim();

            for(AnimalCondition condition : values()) {
                if (condition.name().equalsIgnoreCase(value) || condition.displayName.equalsIgnoreCase(value)) {
                    return condition;
                }
            }

            throw new InvalidDataException("Invalid animal condition '" + value + "'. Accepted: injured, trapped, displaced, abandoned.");
        } else {
            throw new InvalidDataException("Animal condition is missing. Accepted: injured, trapped, displaced, abandoned.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
