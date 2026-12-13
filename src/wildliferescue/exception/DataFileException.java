
package wildliferescue.exception;

// Exception thrown when a file cannot be read, written, or parsed.
public class DataFileException extends WildlifeRescueException {

    private static final long serialVersionUID = 1L;

    public DataFileException(ErrorType type, String message) {
        super(type, message);
    }

    public DataFileException(
            ErrorType type,
            String message,
            Throwable cause
    ) {
        super(type, message, cause);
    }
}
