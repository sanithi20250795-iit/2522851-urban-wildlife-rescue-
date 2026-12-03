package wildliferescue.exception;

/** Base (checked) exception for every business/validation/IO error in the system. */
public class WildlifeRescueException extends Exception {
    private static final long serialVersionUID = 1L;
    private final ErrorType type;

    public WildlifeRescueException(String message) { this(null, message); }
    public WildlifeRescueException(String message, Throwable cause) { this(null, message, cause); }
    public WildlifeRescueException(ErrorType type, String message) { super(message); this.type = type; }
    public WildlifeRescueException(ErrorType type, String message, Throwable cause) { super(message, cause); this.type = type; }

    /** The specific kind of error (null if none was given). */
    public ErrorType getType() { return type; }
}
