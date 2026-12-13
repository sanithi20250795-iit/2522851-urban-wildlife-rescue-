
package wildliferescue.exception;

// Base checked exception for system errors.
public class WildlifeRescueException extends Exception {

    private static final long serialVersionUID = 1L;
    private final ErrorType type;

    public WildlifeRescueException(String message) {
        this(null, message);
    }

    public WildlifeRescueException(String message, Throwable cause) {
        this(null, message, cause);
    }

    public WildlifeRescueException(ErrorType type, String message) {
        super(message);
        this.type = type;
    }

    public WildlifeRescueException(
            ErrorType type,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.type = type;
    }

    // Returns the error type, or null if none was provided.
    public ErrorType getType() {
        return type;
    }
}
