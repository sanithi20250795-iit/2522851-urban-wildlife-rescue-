package wildliferescue.exception;

/** Input or data breaks a validation rule (bad report details, animal type, priority, coordinator, team, status or location). The exact kind is given by {@link #getType()}. */
public class ValidationException extends wildliferescue.exception.WildlifeRescueException {
    private static final long serialVersionUID = 1L;
    public ValidationException(wildlife.exception.ErrorType type, String message) { super(type, message); }
    public ValidationException(wildlife.exception.ErrorType type, String message, Throwable cause) { super(type, message, cause); }
}
