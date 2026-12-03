package wildliferescue.enums;

import java.util.Locale;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Current status of a rescue team. */
public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

    public static TeamStatus fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team status is required.");
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Invalid team status '" + text.trim() + "'. Valid: available, assigned, unavailable.");
        }
    }
}
