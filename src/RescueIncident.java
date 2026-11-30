import java.time.LocalDateTime;
import java.util.*;

public class RescueIncident implements Comparable<RescueIncident> {
    private final String incidentId;
    private final Animal animal;                       // 1 animal
    private final String location;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final List<Equipment> requiredEquipment;
    private final Reporter reporter;
    private final LocalDateTime reportedAt;
    private int priorityScore;
    private PriorityLevel priorityLevel = PriorityLevel.LOW;
    private IncidentStatus status = IncidentStatus.REPORTED;
    private RescueTeam assignedTeam;
    private String assignedTeamId;                     // kept so a loaded file can be re-linked

    public RescueIncident(String incidentId, Animal animal, String location, int numberOfAnimals, boolean immediateDanger,
                          List<Equipment> requiredEquipment, Reporter reporter, LocalDateTime reportedAt) throws InvalidDataException {
        if (location == null || location.isBlank()) throw new InvalidDataException("Incident location is required.");
        if (numberOfAnimals < 1) throw new InvalidDataException("Number of animals must be at least 1.");
        this.incidentId = incidentId;
        this.animal = Objects.requireNonNull(animal);
        this.location = location.trim();
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.requiredEquipment = new ArrayList<>(requiredEquipment);
        this.reporter = Objects.requireNonNull(reporter);
        this.reportedAt = reportedAt == null ? LocalDateTime.now().withNano(0) : reportedAt;
    }

    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public String getLocation() { return location; }
    public int getNumberOfAnimals() { return numberOfAnimals; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<Equipment> getRequiredEquipment() { return Collections.unmodifiableList(requiredEquipment); }
    public Reporter getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public synchronized int getPriorityScore() { return priorityScore; }
    public synchronized PriorityLevel getPriorityLevel() { return priorityLevel; }
    public synchronized IncidentStatus getStatus() { return status; }
    public synchronized RescueTeam getAssignedTeam() { return assignedTeam; }
    public synchronized String getAssignedTeamId() { return assignedTeam != null ? assignedTeam.getTeamId() : assignedTeamId; }

    public synchronized void setPriority(int score, PriorityLevel level) { this.priorityScore = score; this.priorityLevel = level; }
    public synchronized void updateStatus(IncidentStatus s) { this.status = s; }
    public synchronized void assignTeam(RescueTeam team) { this.assignedTeam = team; this.assignedTeamId = team.getTeamId(); this.status = IncidentStatus.ASSIGNED; }
    synchronized void linkTeam(RescueTeam team) { this.assignedTeam = team; }
    synchronized void setAssignedTeamId(String id) { this.assignedTeamId = id; }

    @Override public int compareTo(RescueIncident o) {
        int c = getPriorityLevel().compareTo(o.getPriorityLevel());
        if (c != 0) return c;
        c = Integer.compare(o.getPriorityScore(), getPriorityScore());
        return c != 0 ? c : reportedAt.compareTo(o.reportedAt);
    }

    public String toCsvString() {
        StringBuilder eq = new StringBuilder();
        for (Equipment e : requiredEquipment) { if (eq.length() > 0) eq.append(';'); eq.append(e.toCsvToken()); }
        return FileManager.csv(incidentId, animal.getCategory().name(), animal.getSpecies(), animal.getCondition().name(),
                animal.getTraitFlag() ? "yes" : "no", String.valueOf(numberOfAnimals), location, immediateDanger ? "yes" : "no",
                eq.toString(), reporter.getName(), reporter.getPhone(), reporter.getEmail(), reporter.isStaffMember() ? "yes" : "no",
                reportedAt.toString(), String.valueOf(getPriorityScore()), getPriorityLevel().name(), getStatus().name(),
                getAssignedTeamId() == null ? "" : getAssignedTeamId());
    }

    @Override public String toString() {
        return String.format("%s | %-8s (%3d) | %-18s | %d x %s | %s @ %s | danger=%s | team=%s", incidentId, getPriorityLevel(),
                getPriorityScore(), getStatus(), numberOfAnimals, animal, animal.getCondition(), location,
                immediateDanger ? "YES" : "no", getAssignedTeamId() == null ? "-" : getAssignedTeamId());
    }
}
