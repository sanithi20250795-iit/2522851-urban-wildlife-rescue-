
package wildliferescue.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import wildliferescue.exception.AssignmentException;
import wildliferescue.exception.DataFileException;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalFactory;
import wildliferescue.enums.AnimalType;
import wildliferescue.enums.Condition;
import wildliferescue.model.Equipment;
import wildliferescue.enums.IncidentStatus;
import wildliferescue.enums.Priority;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.enums.TeamStatus;
import wildliferescue.util.AppLogger;
import wildliferescue.validation.CoordinatorValidator;
import wildliferescue.validation.IncidentValidator;
import wildliferescue.validation.TeamValidator;

public class FileManager {

    private static final java.util.logging.Logger LOG =
            AppLogger.get(FileManager.class);

    static final String[] INCIDENT_HEADER = {
            "incidentId", "animalType", "condition", "location", "animalCount",
            "immediateDanger", "specialRequirements", "reporterName",
            "reporterPhone", "reporterEmail", "reportedAt",
            "priorityScore", "priority", "status", "assignedTeamId"
    };

    static final String[] COORDINATOR_HEADER = {
            "coordinatorId", "name", "email", "phone", "password"
    };

    // Supports older files without a password column.
    private static final String[] COORDINATOR_HEADER_OLD = {
            "coordinatorId", "name", "email", "phone"
    };

    static final String[] TEAM_HEADER = {
            "teamId", "name", "members", "animalCategories", "skills",
            "equipment", "status", "maxIncidents"
    };

    // Loads incidents and records invalid rows without stopping the process.
    public LoadResult<RescueIncident> loadIncidents(Path file)
            throws DataFileException {

        List<String> lines = readLines(file);
        checkHeader(lines, INCIDENT_HEADER, file);

        LoadResult<RescueIncident> result = new LoadResult<>();
        Set<String> seenIds = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) continue;

            try {
                RescueIncident incident = rowToIncident(parseCsvLine(lines.get(i)));

                if (!seenIds.add(incident.getIncidentId().toUpperCase(Locale.ROOT))) {
                    throw new AssignmentException(
                            ErrorType.DUPLICATE_INCIDENT,
                            "Duplicate incident ID " + incident.getIncidentId()
                    );
                }

                result.addItem(incident);

            } catch (WildlifeRescueException | RuntimeException e) {
                String msg = file.getFileName() + " line " + (i + 1)
                        + ": " + e.getMessage();

                result.addError(msg);
                LOG.warning("Rejected CSV row - " + msg);
            }
        }

        return result;
    }

    public LoadResult<RescueTeam> loadTeams(Path file)
            throws DataFileException {

        List<String> lines = readLines(file);
        checkHeader(lines, TEAM_HEADER, file);

        LoadResult<RescueTeam> result = new LoadResult<>();
        Set<String> seenIds = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) continue;

            try {
                RescueTeam team = rowToTeam(parseCsvLine(lines.get(i)));

                if (!seenIds.add(team.getId().toUpperCase(Locale.ROOT))) {
                    throw new DataFileException(
                            ErrorType.INVALID_CSV,
                            "Duplicate team ID " + team.getId()
                    );
                }

                result.addItem(team);

            } catch (WildlifeRescueException | RuntimeException e) {
                String msg = file.getFileName() + " line " + (i + 1)
                        + ": " + e.getMessage();

                result.addError(msg);
                LOG.warning("Rejected CSV row - " + msg);
            }
        }

        return result;
    }

    public LoadResult<RescueCoordinator> loadCoordinators(Path file)
            throws DataFileException {

        List<String> lines = readLines(file);

        boolean oldFormat = !lines.isEmpty()
                && parseCsvLine(lines.get(0)).size() == COORDINATOR_HEADER_OLD.length;

        checkHeader(
                lines,
                oldFormat ? COORDINATOR_HEADER_OLD : COORDINATOR_HEADER,
                file
        );

        LoadResult<RescueCoordinator> result = new LoadResult<>();
        Set<String> seenIds = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) continue;

            try {
                List<String> c = parseCsvLine(lines.get(i));

                int expectedColumns = oldFormat
                        ? COORDINATOR_HEADER_OLD.length
                        : COORDINATOR_HEADER.length;

                if (c.size() != expectedColumns) {
                    throw new DataFileException(
                            ErrorType.INVALID_CSV,
                            "expected " + expectedColumns
                                    + " columns but found " + c.size()
                    );
                }

                String password = c.size() > 4 && !c.get(4).trim().isEmpty()
                        ? c.get(4).trim()
                        : null;

                if (password != null) {
                    try {
                        CoordinatorValidator.validatePassword(password);
                    } catch (WildlifeRescueException e) {
                        throw new DataFileException(
                                ErrorType.INVALID_CSV,
                                "invalid password for " + c.get(0)
                                        + " (" + e.getMessage() + ")"
                        );
                    }
                }

                RescueCoordinator coordinator = new RescueCoordinator(
                        CoordinatorValidator.validateId(c.get(0)),
                        IncidentValidator.validateName(c.get(1)),
                        c.get(2),
                        c.get(3),
                        password
                );

                CoordinatorValidator.validate(coordinator);

                if (!seenIds.add(coordinator.getId())) {
                    throw new DataFileException(
                            ErrorType.INVALID_CSV,
                            "duplicate coordinator ID " + coordinator.getId()
                    );
                }

                result.addItem(coordinator);

            } catch (WildlifeRescueException | RuntimeException e) {
                String msg = file.getFileName() + " line " + (i + 1)
                        + ": " + e.getMessage();

                result.addError(msg);
                LOG.warning("Rejected CSV row - " + msg);
            }
        }

        return result;
    }

    private RescueIncident rowToIncident(List<String> c)
            throws WildlifeRescueException {

        if (c.size() != INCIDENT_HEADER.length) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "expected " + INCIDENT_HEADER.length
                            + " columns but found " + c.size()
            );
        }

        String id = c.get(0);

        if (id.isEmpty()) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "incident ID is blank"
            );
        }

        Animal animal = AnimalFactory.create(
                c.get(1),
                parseInt(c.get(4), "animalCount")
        );

        Condition condition = Condition.fromString(c.get(2));
        String location = c.get(3);

        if (location.isEmpty()) {
            throw new ValidationException(
                    ErrorType.MISSING_LOCATION,
                    "incident " + id + " has no location"
            );
        }

        boolean danger = IncidentValidator.parseDanger(c.get(5));
        Set<Equipment> equipment = Equipment.parseList(c.get(6));

        IncidentValidator.validateReporter(c.get(7), c.get(8), c.get(9));

        LocalDateTime reportedAt;

        try {
            reportedAt = LocalDateTime.parse(c.get(10));
        } catch (DateTimeParseException e) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "invalid reportedAt '" + c.get(10)
                            + "' (expected yyyy-MM-ddTHH:mm:ss)"
            );
        }

        RescueIncident incident = new RescueIncident(
                id,
                animal,
                condition,
                location,
                danger,
                equipment,
                new Reporter(
                        IncidentValidator.validateName(c.get(7)),
                        c.get(8),
                        c.get(9)
                ),
                reportedAt
        );

        String scoreText = c.get(11);
        String priorityText = c.get(12);

        if (!scoreText.isEmpty() || !priorityText.isEmpty()) {
            if (scoreText.isEmpty() || priorityText.isEmpty()) {
                throw new ValidationException(
                        ErrorType.INVALID_PRIORITY,
                        "priorityScore and priority must both be filled or both blank"
                );
            }

            int score = parseInt(scoreText, "priorityScore");
            Priority declared = Priority.fromString(priorityText);

            if (Priority.fromScore(score) != declared) {
                throw new ValidationException(
                        ErrorType.INVALID_PRIORITY,
                        "priority " + declared + " does not match score " + score
                );
            }

            incident.setPriority(score, declared);
        }

        IncidentStatus status = IncidentStatus.fromString(c.get(13));
        String teamId = c.get(14);

        if (status.isActive() && teamId.isEmpty()) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "incident " + id + " is " + status
                            + " but has no assigned team"
            );
        }

        incident.setStatus(status);
        incident.setAssignedTeamId(teamId.isEmpty() ? null : teamId);

        return incident;
    }

    private RescueTeam rowToTeam(List<String> c)
            throws WildlifeRescueException {

        if (c.size() != TEAM_HEADER.length) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "expected " + TEAM_HEADER.length
                            + " columns but found " + c.size()
            );
        }

        List<String> members = splitList(c.get(2));

        Set<AnimalType> categories = EnumSet.noneOf(AnimalType.class);

        for (String s : splitList(c.get(3))) {
            categories.add(AnimalType.fromString(s));
        }

        Set<String> skills = new TreeSet<>(splitList(c.get(4)));
        Set<Equipment> equipment = Equipment.parseList(c.get(5));

        RescueTeam team = new RescueTeam(
                c.get(0),
                c.get(1),
                members,
                categories,
                skills,
                equipment,
                TeamStatus.fromString(c.get(6)),
                parseInt(c.get(7), "maxIncidents")
        );

        TeamValidator.validate(team);

        return team;
    }

    // Saves data using CSV format.
    public void saveIncidents(
            Collection<RescueIncident> incidents,
            Path file
    ) throws DataFileException {

        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", INCIDENT_HEADER));

        for (RescueIncident i : incidents) {
            lines.add(toCsvLine(Arrays.asList(
                    i.getIncidentId(),
                    i.getAnimal().getType().name(),
                    i.getCondition().name(),
                    i.getLocation(),
                    String.valueOf(i.getAnimal().getCount()),
                    i.isImmediateDanger() ? "yes" : "no",
                    Equipment.join(i.getRequiredEquipment(), ";"),
                    i.getReporter().getName(),
                    i.getReporter().getPhone(),
                    i.getReporter().getEmail(),
                    i.getReportedAt().truncatedTo(ChronoUnit.SECONDS).toString(),
                    i.getPriority() == null ? "" : String.valueOf(i.getPriorityScore()),
                    i.getPriority() == null ? "" : i.getPriority().name(),
                    i.getStatus().name(),
                    i.getAssignedTeamId() == null ? "" : i.getAssignedTeamId()
            )));
        }

        writeAtomically(file, lines);
        LOG.info("Saved " + incidents.size() + " incident(s) to " + file);
    }

    public void saveCoordinators(
            Collection<RescueCoordinator> coordinators,
            Path file
    ) throws DataFileException {

        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", COORDINATOR_HEADER));

        for (RescueCoordinator c : coordinators) {
            lines.add(toCsvLine(Arrays.asList(
                    c.getId(),
                    c.getName(),
                    c.getEmail(),
                    c.getPhone(),
                    c.hasPassword() ? c.getPassword() : ""
            )));
        }

        writeAtomically(file, lines);
        LOG.info("Saved " + coordinators.size() + " coordinator(s) to " + file);
    }

    public void saveTeams(
            Collection<RescueTeam> teams,
            Path file
    ) throws DataFileException {

        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", TEAM_HEADER));

        for (RescueTeam t : teams) {
            List<String> cats = new ArrayList<>();

            for (AnimalType a : t.getAnimalCategories()) {
                cats.add(a.name());
            }

            lines.add(toCsvLine(Arrays.asList(
                    t.getId(),
                    t.getName(),
                    String.join(";", t.getMembers()),
                    String.join(";", cats),
                    String.join(";", t.getSkills()),
                    Equipment.join(t.getEquipment(), ";"),
                    t.getStatus().name(),
                    String.valueOf(t.getMaxSimultaneousIncidents())
            )));
        }

        writeAtomically(file, lines);
        LOG.info("Saved " + teams.size() + " team(s) to " + file);
    }

    public void writeReport(String text, Path file)
            throws DataFileException {

        writeAtomically(file, Arrays.asList(text.split("\\R", -1)));
        LOG.info("Report written to " + file);
    }

    // Reads a file and handles its encoding and missing-file errors.
    private List<String> readLines(Path file) throws DataFileException {

        try {
            if (!Files.exists(file)) {
                throw new DataFileException(
                        ErrorType.FILE_ERROR,
                        "File not found: " + file
                );
            }

            List<String> lines = new ArrayList<>(
                    Files.readAllLines(file, StandardCharsets.UTF_8)
            );

            if (!lines.isEmpty() && lines.get(0).startsWith("\uFEFF")) {
                lines.set(0, lines.get(0).substring(1));
            }

            return lines;

        } catch (IOException e) {
            throw new DataFileException(
                    ErrorType.FILE_ERROR,
                    "Cannot read " + file + ": " + e.getMessage(),
                    e
            );
        }
    }

    private void checkHeader(
            List<String> lines,
            String[] expected,
            Path file
    ) throws DataFileException {

        if (lines.isEmpty()) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    file.getFileName() + " is empty (header row missing)."
            );
        }

        List<String> actual = parseCsvLine(lines.get(0));
        boolean ok = actual.size() == expected.length;

        for (int i = 0; ok && i < expected.length; i++) {
            ok = actual.get(i).equalsIgnoreCase(expected[i]);
        }

        if (!ok) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    file.getFileName() + " has an invalid header. Expected: "
                            + String.join(",", expected)
            );
        }
    }

    // Writes to a temporary file before replacing the original file.
    private synchronized void writeAtomically(
            Path target,
            List<String> lines
    ) throws DataFileException {

        Path temp = null;

        try {
            Path parent = target.toAbsolutePath().getParent();

            Files.createDirectories(parent);
            temp = Files.createTempFile(parent, "write-", ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);

            try {
                Files.move(
                        temp,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException e) {
                Files.move(
                        temp,
                        target,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException e) {
            throw new DataFileException(
                    ErrorType.FILE_ERROR,
                    "Cannot write " + target + ": " + e.getMessage(),
                    e
            );

        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // No further action is possible here.
                }
            }
        }
    }

    private static int parseInt(String text, String column)
            throws DataFileException {

        try {
            return Integer.parseInt(text.trim());

        } catch (NumberFormatException e) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "column " + column + " must be a whole number (got '"
                            + text + "')"
            );
        }
    }

    private static List<String> splitList(String text) {

        List<String> out = new ArrayList<>();

        for (String s : text.split(";")) {
            if (!s.trim().isEmpty()) {
                out.add(s.trim());
            }
        }

        return out;
    }

    // Splits a CSV line while handling quoted values and escaped quotes.
    public static List<String> parseCsvLine(String line)
            throws DataFileException {

        List<String> fields = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);

            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(ch);
                }

            } else if (ch == '"') {
                inQuotes = true;

            } else if (ch == ',') {
                fields.add(sb.toString().trim());
                sb.setLength(0);

            } else {
                sb.append(ch);
            }
        }

        if (inQuotes) {
            throw new DataFileException(
                    ErrorType.INVALID_CSV,
                    "unterminated quote"
            );
        }

        fields.add(sb.toString().trim());

        return fields;
    }

    public static String toCsvLine(List<String> values) {

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }

            sb.append(escape(values.get(i)));
        }

        return sb.toString();
    }

    private static String escape(String v) {

        String s = v == null
                ? ""
                : v.replace("\r", " ").replace("\n", " ");

        return (s.contains(",") || s.contains("\""))
                ? "\"" + s.replace("\"", "\"\"") + "\""
                : s;
    }
}
