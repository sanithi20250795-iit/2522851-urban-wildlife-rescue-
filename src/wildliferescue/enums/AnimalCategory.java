package wildliferescue.enums;

import wildliferescue.exception.InvalidDataException;

public enum AnimalCategory {
    BIRD("Bird"),
    MAMMAL("Mammal"),
    REPTILE("Reptile");

    private final String displayName;

    private AnimalCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public static AnimalCategory fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String value = text.trim();

            for(AnimalCategory category : values()) {
                if (category.name().equalsIgnoreCase(value) || category.displayName.equalsIgnoreCase(value)) {
                    return category;
                }
            }

            throw new InvalidDataException("Invalid animal type '" + value + "'. Accepted types: bird, mammal, reptile.");
        } else {
            throw new InvalidDataException("Animal type is missing. Accepted types: bird, mammal, reptile.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
