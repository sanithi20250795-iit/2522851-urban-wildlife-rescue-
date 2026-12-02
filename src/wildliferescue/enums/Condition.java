package wildliferescue.enums;

import java.util.Locale;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Condition of the reported animal(s); each carries a weight used in the priority score. */
public enum Condition {
    INJURED(30), TRAPPED(25), ABANDONED(15), DISPLACED(10);

    private final int weight;
    Condition(int weight) { this.weight = weight; }
    public int getWeight() { return weight; }

    public static Condition fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Condition is required (injured, trapped, displaced, abandoned).");
        }
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Invalid condition '" + text.trim()
                    + "'. Valid: injured, trapped, displaced, abandoned.");
        }
    }
}
