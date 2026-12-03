package wildliferescue.exception;

/** A team cannot be assigned (unavailable, incompatible, missing equipment) or an incident ID is duplicated. The exact kind is given by {@link #getType()}. */
public class AssignmentException extends WildlifeRescueException {
    private static final long serialVersionUID = 1L;
    public AssignmentException(ErrorType type, String message) { super(type, message); }
    public AssignmentException(ErrorType type, String message, Throwable cause) { super(type, message, cause); }
}
