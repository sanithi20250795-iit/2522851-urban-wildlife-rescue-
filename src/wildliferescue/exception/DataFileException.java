package wildliferescue.exception;

/** A data file cannot be read or written, or a CSV file/row is malformed. The exact kind is given by {@link #getType()}. */
public class DataFileException extends WildlifeRescueException {
    private static final long serialVersionUID = 1L;
    public DataFileException(ErrorType type, String message) { super(type, message); }
    public DataFileException(ErrorType type, String message, Throwable cause) { super(type, message, cause); }
}
