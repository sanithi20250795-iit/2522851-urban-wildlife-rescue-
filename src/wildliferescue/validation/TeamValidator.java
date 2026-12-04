package wildliferescue.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.model.RescueTeam;

/** "Validate team details" use case. Each field has its own check so the UI can validate immediately. */
public final class TeamValidator {
    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{1,20}$");
    private static final Pattern LETTERS_AND_SPACES = Pattern.compile("^\\p{L}[\\p{L} ]*$");
    private static final Pattern SKILL = Pattern.compile("^\\p{L}[\\p{L} -]*$");
    private static final Pattern EQUIPMENT = Pattern.compile("^\\p{L}[\\p{L}0-9 -]{0,39}$");
    public static final int MAX_WORKLOAD = 20;

    private TeamValidator() { }

    /**
     * Parses equipment typed as a comma separated list (e.g. "ladder, animal carrier"); blank means none.
     * Anything else (semicolons, empty items such as "a,,b", symbols) is rejected with the given error type.
     */
    public static java.util.Set<wildliferescue.model.Equipment> parseEquipment(String text, ErrorType type) throws ValidationException {
        java.util.Set<wildliferescue.model.Equipment> result = new java.util.TreeSet<>();
        if (text == null || text.trim().isEmpty()) return result;
        for (String part : text.split(",", -1)) {
            String item = part.trim();
            if (!EQUIPMENT.matcher(item).matches()) {
                throw new ValidationException(type, "Equipment must be separated by commas only, e.g. ladder, animal carrier "
                        + "(letters, numbers, spaces and hyphens). Problem with '" + item + "'.");
            }
            result.add(new wildliferescue.model.Equipment(item));
        }
        return result;
    }

    public static String validateId(String id) throws ValidationException {
        if (id == null || id.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team ID is required.");
        String t = id.trim();
        if (!ID.matcher(t).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Invalid team ID '" + t + "' (use letters, digits, '-' or '_' only, max 20 characters).");
        }
        return t;
    }

    /** Team names: letters and spaces only. */
    public static String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team name is required.");
        String n = name.trim();
        if (!LETTERS_AND_SPACES.matcher(n).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Team name must contain letters and spaces only (no numbers or symbols).");
        }
        return n.replaceAll(" +", " ");
    }

    /** Member names: letters and spaces only. */
    public static String validateMember(String member) throws ValidationException {
        if (member == null || member.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Member names must not be blank.");
        String m = member.trim();
        if (!LETTERS_AND_SPACES.matcher(m).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Member name '" + m + "' must contain letters and spaces only (no numbers).");
        }
        return m.replaceAll(" +", " ");
    }

    /** Skills: letters only (spaces and '-' allowed, no numbers). Returned lower-case with '-' between words. */
    public static String validateSkill(String skill) throws ValidationException {
        if (skill == null || skill.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Skill names must not be blank.");
        String s = skill.trim();
        if (!SKILL.matcher(s).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Skill '" + s + "' must contain letters only (no numbers or symbols; '-' is allowed).");
        }
        return s.toLowerCase(Locale.ROOT).replaceAll("[ -]+", "-");
    }

    public static void validate(RescueTeam t) throws ValidationException {
        if (t == null) throw new ValidationException(ErrorType.INVALID_TEAM, "Team is missing.");
        validateId(t.getId());
        validateName(t.getName());
        if (t.getMembers().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team " + t.getId() + ": at least one member is required.");
        for (String m : t.getMembers()) validateMember(m);
        if (t.getAnimalCategories().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team " + t.getId() + ": at least one animal category is required.");
        if (t.getSkills().isEmpty()) throw new ValidationException(ErrorType.INVALID_TEAM, "Team " + t.getId() + ": at least one rescue skill is required.");
        for (String s : t.getSkills()) validateSkill(s);
        int max = t.getMaxSimultaneousIncidents();
        if (max < 1 || max > MAX_WORKLOAD) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Team " + t.getId() + ": maximum simultaneous incidents must be 1-" + MAX_WORKLOAD + " (got " + max + ").");
        }
    }
}
