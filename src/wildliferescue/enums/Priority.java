package wildliferescue.enums;

import java.util.Locale;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Priority categories, declared from most to least urgent. */
public enum Priority {
    CRITICAL(70), HIGH(50), MEDIUM(30), LOW(0);

    /** Highest score the calculator can produce. */
    public static final int MAX_SCORE = 110;
    private final int minScore;

    Priority(int minScore) { this.minScore = minScore; }
    public int getMinScore() { return minScore; }

    /** Maps a numeric score to its category. */
    public static Priority fromScore(int score) throws ValidationException {
        if (score < 0 || score > MAX_SCORE) {
            throw new ValidationException(ErrorType.INVALID_PRIORITY, "Priority score " + score + " is outside the valid range 0-" + MAX_SCORE + ".");
        }
        for (Priority p : values()) {
            if (score >= p.minScore) return p;
        }
        return LOW;
    }

    public static Priority fromString(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_PRIORITY, "Priority category is required.");
        }
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(ErrorType.INVALID_PRIORITY, "Invalid priority '" + text.trim() + "'. Valid: critical, high, medium, low.");
        }
    }
}
