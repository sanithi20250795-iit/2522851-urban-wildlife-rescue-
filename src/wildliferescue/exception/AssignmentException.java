
package wildliferescue.exception;

// Exception thrown when a team cannot be assigned or an incident ID is duplicated.
public class AssignmentException extends WildlifeRescueException {

    private static final long serialVersionUID = 1L;

    public AssignmentException(ErrorType type, String message) {
        super(type, message);
    }

    public AssignmentException(
            ErrorType type,
            String message,
            Throwable cause
    ) {
        super(type, message, cause);
    }
}
