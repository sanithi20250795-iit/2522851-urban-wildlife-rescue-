
package wildliferescue.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.model.RescueTeam;

public final class TeamValidator {

    // Patterns used to check team details.
    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{1,20}$");
    private static final Pattern LETTERS_AND_SPACES = Pattern.compile("^\\p{L}[\\p{L} ]*$");
    private static final Pattern SKILL = Pattern.compile("^\\p{L}[\\p{L} -]*$");
    private static final Pattern EQUIPMENT = Pattern.compile("^\\p{L}[\\p{L}0-9 -]{0,39}$");

    public static final int MAX_WORKLOAD = 20;

    private TeamValidator() { }

    // Converts comma separated equipment names into a sorted set.
    public static java.util.Set<wildliferescue.model.Equipment> parseEquipment(String text, ErrorType type) throws ValidationException {
        java.util.Set<wildliferescue.model.Equipment> result = new java.util.TreeSet<>();

        if (text == null || text.trim().isEmpty()) return result;

        for (String part : text.split(",", -1)) {
            String item = part.trim();

            if (!EQUIPMENT.matcher(item).matches()) {
                throw new ValidationException(type, "Enter equipment using commas, for example: ladder, animal carrier "
                        + "(letters, numbers, spaces and hyphens only). Invalid item: '" + item + "'.");
            }

            result.add(new wildliferescue.model.Equipment(item));
        }

        return result;
    }

    // Same as parseEquipment, but at least one item of equipment must be entered (used when registering a team).
    public static java.util.Set<wildliferescue.model.Equipment> parseRequiredEquipment(String text, ErrorType type) throws ValidationException {
        java.util.Set<wildliferescue.model.Equipment> result = parseEquipment(text, type);

        if (result.isEmpty()) {
            throw new ValidationException(type, "Equipment is required. Enter at least one item, for example: ladder, animal carrier.");
        }

        return result;
    }

    public static String validateId(String id) throws ValidationException {
        if (id == null || id.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter a team ID.");
        }

        String t = id.trim();

        if (!ID.matcher(t).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team ID '" + t + "' is not valid. Use letters, digits, '-' or '_' (maximum 20 characters).");
        }

        return t;
    }

    // Checks that names contain only letters and spaces.
    public static String validateName(String name) throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter a team name.");
        }

        String n = name.trim();

        if (!LETTERS_AND_SPACES.matcher(n).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team name can contain letters and spaces only.");
        }

        return n.replaceAll(" +", " ");
    }

    public static String validateMember(String member) throws ValidationException {
        if (member == null || member.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter a member name.");
        }

        String m = member.trim();

        if (!LETTERS_AND_SPACES.matcher(m).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Member name '" + m + "' must contain letters and spaces only.");
        }

        return m.replaceAll(" +", " ");
    }

    // Converts skill names to lowercase and replaces spaces with hyphens.
    public static String validateSkill(String skill) throws ValidationException {
        if (skill == null || skill.trim().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter a skill name.");
        }

        String s = skill.trim();

        if (!SKILL.matcher(s).matches()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Skill '" + s + "' is invalid. Use letters, spaces or hyphens only.");
        }

        return s.toLowerCase(Locale.ROOT).replaceAll("[ -]+", "-");
    }

    public static void validate(RescueTeam t) throws ValidationException {
        if (t == null) {
            throw new ValidationException(ErrorType.INVALID_TEAM, "No rescue team was provided.");
        }

        validateId(t.getId());
        validateName(t.getName());

        if (t.getMembers().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team " + t.getId() + " must have at least one member.");
        }

        for (String m : t.getMembers()) validateMember(m);

        if (t.getAnimalCategories().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team " + t.getId() + " must have at least one animal category.");
        }

        if (t.getSkills().isEmpty()) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team " + t.getId() + " must have at least one rescue skill.");
        }

        for (String s : t.getSkills()) validateSkill(s);

        // Checks the team's maximum workload.
        int max = t.getMaxSimultaneousIncidents();

        if (max < 1 || max > MAX_WORKLOAD) {
            throw new ValidationException(ErrorType.INVALID_TEAM,
                    "Team " + t.getId() + ": maximum simultaneous incidents must be between 1 and "
                            + MAX_WORKLOAD + " (currently " + max + ").");
        }
    }
}
