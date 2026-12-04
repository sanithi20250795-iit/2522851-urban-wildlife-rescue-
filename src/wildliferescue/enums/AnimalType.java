package wildliferescue.enums;

import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

import java.util.Locale;

/** Supported animal categories. OTHER covers every animal that is not a bird, mammal or reptile. */
public enum AnimalType {
    BIRD, REPTILE, MAMMAL, OTHER;

    /** Lower-case names for messages, e.g. "bird, reptile, mammal, other". */
    public static String validNames() {
        StringBuilder sb = new StringBuilder();
        for (AnimalType t : values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.name().toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    /** Parses user/CSV text into an AnimalType. */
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
