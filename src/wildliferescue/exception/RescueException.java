package wildliferescue.exception;

public class RescueException extends Exception {
    private static final long serialVersionUID = 1L;

    public RescueException(String message) {
        super(message);
    }

    public RescueException(String message, Throwable cause) {
        super(message, cause);
    }
}
