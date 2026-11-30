import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class IncidentManager {
    private final List<RescueIncident> incidents = new CopyOnWriteArrayList<>();
    private final List<RescueTeam> teams = new CopyOnWriteArrayList<>();
    private final PriorityCalculator priorityCalculator = new PriorityCalculator();
    private final TeamMatcher teamMatcher = new TeamMatcher();
    private final FileManager fileManager;
    private final ExecutorService executor = Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r); t.setDaemon(true); return t; });

    public IncidentManager() { this(new FileManager()); }
    public IncidentManager(FileManager fileManager) { this.fileManager = fileManager; }

    // ---------- reporting ----------
    /** data = {animalType, species, condition, location, count, danger(yes/no), equipment(;), reporterName, phone, email, staff(yes/no), trait}. */
    public synchronized RescueIncident reportIncident(String[] data) throws RescueException {
        if (data == null || data.length < 8) throw new InvalidDataException("Incident report needs at least 8 fields.");
        Animal animal = Animal.create(f(data, 0), f(data, 1), f(data, 2), f(data, 11));
        String location = f(data, 3);
        int count;
        try { count = Integer.parseInt(f(data, 4)); }
        catch (NumberFormatException e) { throw new InvalidDataException("Number of animals must be a whole number."); }
        boolean danger = yesNo(f(data, 5), "Immediate danger");
        String id = nextIncidentId();
        List<Equipment> required = Equipment.parseList(f(data, 6), "REQ-" + id);
        String phone = f(data, 8), email = f(data, 9);
        Reporter reporter = new Reporter("REP-" + Math.abs((f(data, 7) + phone + email).hashCode() % 100000), f(data, 7), phone, email,
                f(data, 10).equalsIgnoreCase("yes"));
        RescueIncident inc = new RescueIncident(id, animal, location, count, danger, required, reporter, LocalDateTime.now().withNano(0));
        if (findIncidentOrNull(id) != null) throw new DuplicateIncidentException("Duplicate incident ID: " + id);
        priorityCalculator.assess(inc);
        reporter.addReportedIncident(inc);
        inc.updateStatus(teamMatcher.findSuitableTeams(inc, teams).isEmpty() ? IncidentStatus.PENDING_ASSIGNMENT : IncidentStatus.REPORTED);
        incidents.add(inc);
        AppLogger.info("Reported " + inc);
        return inc;
    }

    /** data = {teamId, members(;), categories(;), skills(;), equipment(name:qty;), maxSimultaneous, status(optional)}. */
    public synchronized RescueTeam registerTeam(String[] data) throws RescueException {
        if (data == null || data.length < 6) throw new InvalidDataException("Team registration needs at least 6 fields.");
        List<AnimalCategory> cats = new ArrayList<>();
        for (String c : f(data, 2).split(";")) if (!c.isBlank()) cats.add(AnimalCategory.parse(c));
        List<String> members = new ArrayList<>(), skills = new ArrayList<>();
        for (String m : f(data, 1).split(";")) if (!m.isBlank()) members.add(m.trim());
        for (String s : f(data, 3).split(";")) if (!s.isBlank()) skills.add(s.trim());
        int max;
        try { max = Integer.parseInt(f(data, 5)); }
        catch (NumberFormatException e) { throw new InvalidDataException("Max simultaneous incidents must be a number."); }
        TeamStatus st = f(data, 6).isEmpty() ? TeamStatus.AVAILABLE : TeamStatus.parse(f(data, 6));
        RescueTeam t = new RescueTeam(f(data, 0), members, cats, skills, Equipment.parseList(f(data, 4), "EQ-" + f(data, 0).toUpperCase()), st, max, 0);
        if (findTeamOrNull(t.getTeamId()) != null) throw new InvalidDataException("Team ID already exists: " + t.getTeamId());
        teams.add(t);
        refreshPending();
        AppLogger.info("Registered team " + t.getTeamId());
        return t;
    }

    // ---------- search / assign / status ----------
    public List<RescueTeam> searchAvailableTeams(String incidentId) throws RescueException {
        return teamMatcher.findSuitableTeams(findIncident(incidentId), teams);
    }

    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident inc = findIncident(incidentId);
        if (inc.getStatus() == IncidentStatus.COMPLETED || inc.getAssignedTeam() != null)
            throw new InvalidDataException("Incident " + inc.getIncidentId() + " is already " + inc.getStatus() + " / has a team.");
        RescueTeam t = findTeam(teamId);
        teamMatcher.checkEligibility(t, inc);
        t.assignIncident(inc);
        inc.assignTeam(t);
        AppLogger.info("Assigned " + t.getTeamId() + " to " + inc.getIncidentId());
    }