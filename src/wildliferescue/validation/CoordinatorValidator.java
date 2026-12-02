package wildliferescue.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.model.RescueCoordinator;

/** Validation for rescue coordinator profiles. ID format: "RC" followed by exactly three digits (e.g. RC001). */
public final class CoordinatorValidator {
    private static final Pattern ID = Pattern.compile("^RC\\d{3}$");

    private CoordinatorValidator() { }

    /** Returns the ID normalised to upper case (rc001 -> RC001). */
    public static String validateId(String id) throws ValidationException {
        if (id == null || id.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_COORDINATOR, "Coordinator ID is required.");
        String t = id.trim().toUpperCase(Locale.ROOT);
        if (!ID.matcher(t).matches()) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR, "Invalid coordinator ID '" + id.trim() + "'. Use the format RCXXX, e.g. RC001.");
        }
        return t;
    }

    public static void validate(RescueCoordinator c) throws WildlifeRescueException {
        validateId(c.getId());
        IncidentValidator.validateName(c.getName());
        IncidentValidator.validateEmail(c.getEmail());
        IncidentValidator.validatePhone(c.getPhone());
    }
}
