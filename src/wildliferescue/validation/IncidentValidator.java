package wildliferescue.validation;

import wildliferescue.model.AnimalFactory;
import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.enums.AnimalType;
import wildliferescue.enums.Condition;

/** "Validate report details" use case: checks every field of an incident report. */
public final class IncidentValidator {
    private static final Pattern NAME = Pattern.compile("^\\p{L}[\\p{L} ]*$");
    private static final Pattern PHONE = Pattern.compile("^\\d{10}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private IncidentValidator() { }

    /** Validates a whole report; throws the specific exception for the first problem found. */
    public static void validate(ReportRequest r) throws WildlifeRescueException {
        if (r == null) throw new ValidationException(ErrorType.INVALID_REPORT, "Report is missing.");
        AnimalType.fromString(r.getAnimalType());
        Condition.fromString(r.getCondition());
        requireLocation(r.getLocation());
        parseCount(r.getCount());
        parseDanger(r.getImmediateDanger());
        validateReporter(r.getReporterName(), r.getReporterPhone(), r.getReporterEmail());
    }

    public static String requireLocation(String location) throws ValidationException {
        if (location == null || location.trim().isEmpty()) {
            throw new ValidationException(ErrorType.MISSING_LOCATION, "Incident location is required.");
        }
        return location.trim();
    }

    public static int parseCount(String text) throws ValidationException {
        if (text == null || text.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_REPORT, "Number of animals is required.");
        try {
            int n = Integer.parseInt(text.trim());
            if (n < 1 || n > AnimalFactory.MAX_ANIMALS) {
                throw new ValidationException(ErrorType.INVALID_REPORT, "Number of animals must be between 1 and " + AnimalFactory.MAX_ANIMALS + ".");
            }
            return n;
        } catch (NumberFormatException e) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Number of animals must be a whole number (got '" + text.trim() + "').");
        }
    }

    /** Accepts yes/no, y/n, true/false. */
    public static boolean parseDanger(String text) throws ValidationException {
        if (text == null) throw new ValidationException(ErrorType.INVALID_REPORT, "Immediate danger must be Yes or No.");
        String t = text.trim().toLowerCase(Locale.ROOT);
        if (t.equals("yes") || t.equals("y") || t.equals("true")) return true;
        if (t.equals("no") || t.equals("n") || t.equals("false")) return false;
        throw new ValidationException(ErrorType.INVALID_REPORT, "Immediate danger must be Yes or No (got '" + text.trim() + "').");
    }

    /** Person names: letters and spaces only (no digits or symbols). Returns the trimmed name. */
    public static String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_REPORT, "Name is required.");
        String n = name.trim();
        if (!NAME.matcher(n).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Name must contain letters and spaces only (no numbers or symbols).");
        }
        return n.replaceAll(" +", " ");
    }

    /** Phone numbers: exactly 10 digits. */
    public static String validatePhone(String phone) throws ValidationException {
        if (phone == null || phone.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_REPORT, "Phone number is required.");
        String p = phone.trim();
        if (!PHONE.matcher(p).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Phone number must contain exactly 10 digits (digits only).");
        }
        return p;
    }

    /** Email addresses: must contain '@' with text before it and a domain after it. */
    public static String validateEmail(String email) throws ValidationException {
        if (email == null || email.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_REPORT, "Email address is required.");
        String e = email.trim();
        if (!EMAIL.matcher(e).matches()) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Email must be a valid address containing '@' (e.g. name@example.com).");
        }
        return e;
    }

    public static void validateReporter(String name, String phone, String email) throws ValidationException {
        validateName(name);
        validatePhone(phone);
        validateEmail(email);
    }

    /** Helper used by UI prompts. */
    public static String validateAnimalType(String text) throws ValidationException {
        return AnimalType.fromString(text).name();
    }
}
