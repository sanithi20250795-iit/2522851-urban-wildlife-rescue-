
package wildliferescue.validation;

import wildliferescue.model.AnimalFactory;
import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.enums.AnimalType;
import wildliferescue.enums.Condition;

public final class IncidentValidator {

    // Patterns for validating reporter details.
    private static final Pattern NAME = Pattern.compile("^\\p{L}[\\p{L} ]*$");
    private static final Pattern PHONE = Pattern.compile("^\\d{10}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private IncidentValidator() { }

    // Checks all incident report fields.
    public static void validate(ReportRequest r) throws WildlifeRescueException {
        if (r == null) throw new ValidationException(ErrorType.INVALID_REPORT, "No incident report was provided.");

        AnimalType.fromString(r.getAnimalType());
        Condition.fromString(r.getCondition());
        requireLocation(r.getLocation());
        parseCount(r.getCount());
        parseDanger(r.getImmediateDanger());
        validateReporter(r.getReporterName(), r.getReporterPhone(), r.getReporterEmail());
    }

    public static String requireLocation(String location) throws ValidationException {
        if (location == null || location.trim().isEmpty()) {
            throw new ValidationException(ErrorType.MISSING_LOCATION, "Please provide the incident location.");
        }
        return location.trim();
    }

    // Converts the animal count into a number and checks its range.
    public static int parseCount(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Please enter the number of animals.");
        }

        try {
            int n = Integer.parseInt(text.trim());

            if (n < 1 || n > AnimalFactory.MAX_ANIMALS) {
                throw new ValidationException(ErrorType.INVALID_REPORT,
                        "Animal count must be between 1 and " + AnimalFactory.MAX_ANIMALS + ".");
            }

            return n;
        } catch (NumberFormatException e) {
            throw new ValidationException(ErrorType.INVALID_REPORT,
                    "Please enter a whole number for the animal count (entered: '" + text.trim() + "').");
        }
    }

    // Accepts yes/no, y/n, and true/false values.
    public static boolean parseDanger(String text) throws ValidationException {
        if (text == null) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Please specify whether there is immediate danger (Yes or No).");
        }

        String t = text.trim().toLowerCase(Locale.ROOT);

        if (t.equals("yes") || t.equals("y") || t.equals("true")) return true;
        if (t.equals("no") || t.equals("n") || t.equals("false")) return false;

        throw new ValidationException(ErrorType.INVALID_REPORT,
                "Enter Yes or No for immediate danger (entered: '" + text.trim() + "').");
    }

    public static String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Please enter your name.");
        }

        String n = name.trim();

        if (!NAME.matcher(n).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT,
                    "Name can contain letters and spaces only.");
        }

        return n.replaceAll(" +", " ");
    }

    // Checks that the phone number contains exactly 10 digits.
    public static String validatePhone(String phone) throws ValidationException {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Please enter a phone number.");
        }

        String p = phone.trim();

        if (!PHONE.matcher(p).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT,
                    "Phone number must have exactly 10 digits.");
        }

        return p;
    }

    public static String validateEmail(String email) throws ValidationException {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Please enter an email address.");
        }

        String e = email.trim();

        if (!EMAIL.matcher(e).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT,
                    "Please enter a valid email address (e.g. name@example.com).");
        }

        return e;
    }

    // Validates all reporter contact details.
    public static void validateReporter(String name, String phone, String email) throws ValidationException {
        validateName(name);
        validatePhone(phone);
        validateEmail(email);
    }

    // Converts the entered animal type into its enum value.
    public static String validateAnimalType(String text) throws ValidationException {
        return AnimalType.fromString(text).name();
    }
}
