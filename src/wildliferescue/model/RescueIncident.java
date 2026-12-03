package wildliferescue.model;

import wildliferescue.enums.Condition;
import wildliferescue.enums.IncidentStatus;
import wildliferescue.enums.Priority;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A reported rescue incident. Natural ordering = most urgent first (higher score, then earlier report),
 * which is the Java equivalent of overloading the comparison operators.
 */
public class RescueIncident implements Comparable<RescueIncident> {
    private final String incidentId;
    private final Animal animal;
    private final Condition condition;
    private final String location;
    private final boolean immediateDanger;
    private final Set<Equipment> requiredEquipment;
    private final Reporter reporter;
    private final LocalDateTime reportedAt;

    private int priorityScore = -1;
    private Priority priority;
    private IncidentStatus status = IncidentStatus.REPORTED;
    private String assignedTeamId;

    public RescueIncident(String incidentId, Animal animal, Condition condition, String location,
                          boolean immediateDanger, Set<Equipment> requiredEquipment,
                          Reporter reporter, LocalDateTime reportedAt) {
        this.incidentId = incidentId;
        this.animal = animal;
        this.condition = condition;
        this.location = location;
        this.immediateDanger = immediateDanger;
        this.requiredEquipment = Collections.unmodifiableSet(new java.util.TreeSet<>(requiredEquipment));
        this.reporter = reporter;
        this.reportedAt = reportedAt;
    }

    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public Condition getCondition() { return condition; }
    public String getLocation() { return location; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public Set<Equipment> getRequiredEquipment() { return requiredEquipment; }
    public Reporter getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }

    public synchronized int getPriorityScore() { return priorityScore; }
    public synchronized Priority getPriority() { return priority; }
    public synchronized IncidentStatus getStatus() { return status; }
    public synchronized String getAssignedTeamId() { return assignedTeamId; }

    public synchronized void setPriority(int score, Priority category) {
        this.priorityScore = score;
        this.priority = category;
    }
    public synchronized void setStatus(IncidentStatus status) { this.status = status; }
    public synchronized void setAssignedTeamId(String teamId) { this.assignedTeamId = teamId; }

    /** Skills a team needs: animal handling, plus first aid if the animal is injured. */
    public Set<String> getRequiredSkills() {
        Set<String> skills = new LinkedHashSet<>();
        skills.add(animal.getRequiredSkill());
        if (condition == Condition.INJURED) skills.add("first-aid");
        return skills;
    }

    @Override public int compareTo(RescueIncident other) {
        int byScore = Integer.compare(other.getPriorityScore(), this.getPriorityScore());
        if (byScore != 0) return byScore;
        int byTime = reportedAt.compareTo(other.reportedAt);
        return byTime != 0 ? byTime : incidentId.compareTo(other.incidentId);
    }

    @Override public boolean equals(Object o) {
        return o instanceof RescueIncident && incidentId.equalsIgnoreCase(((RescueIncident) o).incidentId);
    }
    @Override public int hashCode() { return incidentId.toLowerCase().hashCode(); }

    /** One-line summary. The numeric score is only included for the Rescue Coordinator's views. */
    public String toSummary(boolean showScore) {
        String category = getPriority() == null ? "-" : getPriority().name();
        if (showScore) {
            return String.format("%-9s %-8s %-3d %-19s %-14s %s", incidentId, category, getPriorityScore(),
                    getStatus(), animal, location);
        }
        return String.format("%-9s %-8s %-19s %-14s %s", incidentId, category, getStatus(), animal, location);
    }

    @Override public String toString() { return toSummary(true); }
}
