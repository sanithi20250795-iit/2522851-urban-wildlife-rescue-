
package wildliferescue.exception;

// Exception thrown when a requested team or incident cannot be found.
public class NotFoundException extends WildlifeRescueException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(ErrorType type, String message) {
        super(type, message);
    }

    public NotFoundException(
            ErrorType type,
            String message,
            Throwable cause
    ) {
        super(type, message, cause);
    }
}
