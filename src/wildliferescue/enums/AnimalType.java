package wildliferescue.enums;

import java.util.Locale;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Supported animal categories. */
public enum AnimalType {
    BIRD, REPTILE, MAMMAL, AMPHIBIAN;

    /** Parses user/CSV text into an AnimalType. */
    public static AnimalType fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_ANIMAL_TYPE, "Animal type is required (bird, reptile, mammal or amphibian).");
        }
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_ANIMAL_TYPE, "Invalid animal type '" + text.trim()
                    + "'. Valid types: bird, reptile, mammal, amphibian.");
        }
    }
}
