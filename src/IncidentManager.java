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

    public synchronized void updateStatus(String incidentId, IncidentStatus status) throws RescueException {
        RescueIncident inc = findIncident(incidentId);
        IncidentStatus cur = inc.getStatus();
        boolean ok = (cur == IncidentStatus.ASSIGNED && (status == IncidentStatus.IN_PROGRESS || status == IncidentStatus.COMPLETED))
                || (cur == IncidentStatus.IN_PROGRESS && status == IncidentStatus.COMPLETED);
        if (!ok) throw new InvalidDataException("Cannot change status from " + cur + " to " + status + ".");
        inc.updateStatus(status);
        if (status == IncidentStatus.COMPLETED && inc.getAssignedTeam() != null) { inc.getAssignedTeam().completeIncident(); refreshPending(); }
        AppLogger.info(incidentId + ": " + cur + " -> " + status);
    }

    public RescueIncident viewIncident(String incidentId) throws RescueException { return findIncident(incidentId); }

    public synchronized int refreshPending() {
        int moved = 0;
        for (RescueIncident i : incidents)
            if (i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT && !teamMatcher.findSuitableTeams(i, teams).isEmpty()) {
                i.updateStatus(IncidentStatus.REPORTED); moved++;
            }
        return moved;
    }

    public void processReportsConcurrently(List<String[]> reports) {
        try {
            System.out.println("-- Stage 1: processing " + reports.size() + " reports in parallel --");
            List<String> newIds = Collections.synchronizedList(new ArrayList<>());
            List<Callable<String>> intake = new ArrayList<>();
            for (String[] r : reports) intake.add(() -> {
                try { RescueIncident i = reportIncident(r); newIds.add(i.getIncidentId()); return "[" + Thread.currentThread().getName() + "] OK " + i; }
                catch (RescueException e) { return "[" + Thread.currentThread().getName() + "] REJECTED: " + e.getMessage(); }
            });
            printAll(executor.invokeAll(intake));

            System.out.println("-- Stage 2: recalculating priorities in parallel --");
            List<Callable<String>> prio = new ArrayList<>();
            for (RescueIncident i : incidents) prio.add(() -> {
                priorityCalculator.assess(i);
                return "[" + Thread.currentThread().getName() + "] " + i.getIncidentId() + " -> " + i.getPriorityScore() + " " + i.getPriorityLevel();
            });
            printAll(executor.invokeAll(prio));

            System.out.println("-- Stage 3: searching teams for new/pending incidents in parallel --");
            List<Callable<String>> search = new ArrayList<>();
            for (RescueIncident i : incidents)
                if (newIds.contains(i.getIncidentId()) || i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) search.add(() -> {
                    List<String> ids = new ArrayList<>();
                    for (RescueTeam t : teamMatcher.findSuitableTeams(i, teams)) ids.add(t.getTeamId());
                    return "[" + Thread.currentThread().getName() + "] " + i.getIncidentId() + " suitable teams: " + (ids.isEmpty() ? "none (pending)" : ids);
                });
            printAll(executor.invokeAll(search));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printAll(List<Future<String>> fs) throws InterruptedException {
        for (Future<String> f : fs) {
            try { System.out.println("  " + f.get()); } catch (ExecutionException e) { System.out.println("  error: " + e.getCause()); }
        }
    }
    public void shutdown() { executor.shutdown(); }

    public String buildReport() {
        List<RescueIncident> done = new ArrayList<>(), open = new ArrayList<>();
        for (RescueIncident i : getIncidents()) (i.getStatus() == IncidentStatus.COMPLETED ? done : open).add(i);
        StringBuilder sb = new StringBuilder("=== RESCUE REPORT (" + LocalDateTime.now().withNano(0) + ") ===\n");
        sb.append("Total: ").append(incidents.size()).append(" | Completed: ").append(done.size()).append(" | Pending/active: ").append(open.size()).append("\n");
        sb.append("--- COMPLETED ---\n");
        if (done.isEmpty()) sb.append("(none)\n"); for (RescueIncident i : done) sb.append(i).append('\n');
        sb.append("--- PENDING / ACTIVE (by priority) ---\n");
        if (open.isEmpty()) sb.append("(none)\n"); for (RescueIncident i : open) sb.append(i).append('\n');
        return sb.toString();
    }

    public void generateReport() throws FileOperationException {
        String report = buildReport();
        System.out.println(report);
        fileManager.writeReport(report);
    }

    public void loadData() throws FileOperationException {
        for (RescueTeam t : fileManager.loadTeams()) if (findTeamOrNull(t.getTeamId()) == null) teams.add(t);
        for (RescueIncident i : fileManager.loadIncidents()) {
            if (findIncidentOrNull(i.getIncidentId()) != null) { fileManager.getWarnings().add("duplicate incident ID " + i.getIncidentId() + " ignored"); continue; }
            String tid = i.getAssignedTeamId();
            if (tid != null) {
                RescueTeam t = findTeamOrNull(tid);
                if (t != null) i.linkTeam(t); else fileManager.getWarnings().add(i.getIncidentId() + ": unknown team " + tid);
            }
            incidents.add(i);
        }
        fileManager.getWarnings().forEach(AppLogger::warn);
    }
    public List<String> getLoadWarnings() { return fileManager.getWarnings(); }

    public void saveData() throws FileOperationException {
        fileManager.saveIncidents(getIncidents());
        fileManager.saveTeams(getTeams());
        AppLogger.info("Data saved");
    }

    public List<RescueIncident> getIncidents() { List<RescueIncident> l = new ArrayList<>(incidents); Collections.sort(l); return l; }
    public List<RescueTeam> getTeams() { List<RescueTeam> l = new ArrayList<>(teams); l.sort(Comparator.comparing(RescueTeam::getTeamId)); return l; }

    private RescueIncident findIncidentOrNull(String id) { for (RescueIncident i : incidents) if (i.getIncidentId().equalsIgnoreCase(id)) return i; return null; }
    private RescueTeam findTeamOrNull(String id) { for (RescueTeam t : teams) if (t.getTeamId().equalsIgnoreCase(id)) return t; return null; }
    private RescueIncident findIncident(String id) throws InvalidDataException {
        RescueIncident i = id == null ? null : findIncidentOrNull(id.trim());
        if (i == null) throw new InvalidDataException("Incident not found: " + id);
        return i;
    }
    private RescueTeam findTeam(String id) throws InvalidDataException {
        RescueTeam t = id == null ? null : findTeamOrNull(id.trim());
        if (t == null) throw new InvalidDataException("Team not found: " + id);
        return t;
    }

    private String nextIncidentId() {
        int max = 0;
        for (RescueIncident i : incidents) {
            try { max = Math.max(max, Integer.parseInt(i.getIncidentId().substring(i.getIncidentId().lastIndexOf('-') + 1))); }
            catch (RuntimeException ignored) { /* non-numeric id */ }
        }
        return String.format("INC-%04d", max + 1);
    }
    private static String f(String[] d, int i) { return i < d.length && d[i] != null ? d[i].trim() : ""; }
    private static boolean yesNo(String s, String what) throws InvalidDataException {
        String v = s.toLowerCase();
        if (v.equals("yes") || v.equals("y") || v.equals("true")) return true;
        if (v.equals("no") || v.equals("n") || v.equals("false")) return false;
        throw new InvalidDataException(what + " must be Yes or No.");
    }
}
