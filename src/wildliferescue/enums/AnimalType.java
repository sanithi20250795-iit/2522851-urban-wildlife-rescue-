package wildliferescue.enums;

import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

import java.util.Locale;

public enum AnimalType {
    BIRD, REPTILE, MAMMAL, OTHER;

    // Builds the list of supported animal types.
    public static String validNames() {
        StringBuilder sb = new StringBuilder();
        for (AnimalType t : values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.name().toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    // Converts user input into an animal type.
    public static AnimalType fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_ANIMAL_TYPE, "Animal type is required (" + validNames() + ").");
        }
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_ANIMAL_TYPE, "Invalid animal type '" + text.trim()
                    + "'. Valid types: " + validNames() + ".");
        }
    }
}
