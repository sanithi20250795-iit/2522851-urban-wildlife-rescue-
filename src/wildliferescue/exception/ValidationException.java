package wildliferescue.exception;

// Exception thrown when input or data fails validation.
public class ValidationException extends WildlifeRescueException {

    private static final long serialVersionUID = 1L;

    public ValidationException(ErrorType type, String message) {
        super(type, message);
    }

    public ValidationException(
            ErrorType type,
            String message,
            Throwable cause
    ) {
        super(type, message, cause);
    }
}
