package wildliferescue.exception;

/** A team or incident with the given ID does not exist. The exact kind is given by {@link #getType()}. */
public class NotFoundException extends WildlifeRescueException {
    private static final long serialVersionUID = 1L;
    public NotFoundException(ErrorType type, String message) { super(type, message); }
    public NotFoundException(ErrorType type, String message, Throwable cause) { super(type, message, cause); }
}
