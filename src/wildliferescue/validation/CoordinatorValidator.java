
package wildliferescue.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.model.RescueCoordinator;

public final class CoordinatorValidator {

    // Checks the coordinator ID format.
    private static final Pattern ID = Pattern.compile("^RC\\d{3}$");

    private CoordinatorValidator() { }

    // Converts the coordinator ID to uppercase and validates it.
    public static String validateId(String id) throws ValidationException {
        if (id == null || id.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR, "Please enter a coordinator ID.");
        }

        String t = id.trim().toUpperCase(Locale.ROOT);

        if (!ID.matcher(t).matches()) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR,
                    "Coordinator ID '" + id.trim() + "' is invalid. Use the format RC001 (RC followed by three digits).");
        }

        return t;
    }

    // Checks the password length and required characters.
    public static String validatePassword(String password) throws ValidationException {
        if (password == null || password.isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR, "Please enter a password.");
        }

        if (password.length() < 6 || password.length() > 64) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR,
                    "Password must contain between 6 and 64 characters.");
        }

        if (password.chars().anyMatch(Character::isWhitespace)) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR,
                    "Password cannot contain spaces.");
        }

        if (password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit)) {
            throw new ValidationException(ErrorType.INVALID_COORDINATOR,
                    "Password must include at least one letter and one number.");
        }

        return password;
    }

    // Validates the coordinator's profile details.
    public static void validate(RescueCoordinator c) throws WildlifeRescueException {
        validateId(c.getId());
        IncidentValidator.validateName(c.getName());
        IncidentValidator.validateEmail(c.getEmail());
        IncidentValidator.validatePhone(c.getPhone());
    }
}
