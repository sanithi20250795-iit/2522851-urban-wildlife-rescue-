package wildliferescue.model;

import wildliferescue.enums.Action;
import wildliferescue.enums.AnimalType;
import wildliferescue.enums.TeamStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import wildliferescue.exception.AssignmentException;
import wildliferescue.exception.ErrorType;

/**
 * A rescue team profile. Also an actor (Staff) in the use case diagram.
 * Workload and status are mutable and accessed from several threads, so those methods are synchronized.
 */
public class RescueTeam extends Staff {
    private final List<String> members;
    private final Set<AnimalType> animalCategories;
    private final Set<String> skills;
    private final Set<Equipment> equipment;
    private final int maxSimultaneousIncidents;
    private TeamStatus status;
    private int currentLoad;

    public RescueTeam(String teamId, String name, List<String> members, Set<AnimalType> animalCategories,
                      Set<String> skills, Set<Equipment> equipment, TeamStatus status, int maxSimultaneousIncidents) {
        super(teamId == null ? "" : teamId.trim(), name == null ? "" : name.trim());
        this.members = new ArrayList<>(members);
        this.animalCategories = animalCategories.isEmpty() ? EnumSet.noneOf(AnimalType.class) : EnumSet.copyOf(animalCategories);
        this.skills = new TreeSet<>();
        for (String s : skills) this.skills.add(s.trim().toLowerCase(Locale.ROOT));
        this.equipment = new TreeSet<>(equipment);
        this.status = status;
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        refreshStatus();
    }

    @Override public String getRole() { return "Rescue Team"; }
    @Override public Set<Action> allowedActions() {
        return EnumSet.of(Action.REPORT_INCIDENT, Action.VIEW_INCIDENT, Action.UPDATE_STATUS);
    }

    public List<String> getMembers() { return Collections.unmodifiableList(members); }
    public Set<AnimalType> getAnimalCategories() { return Collections.unmodifiableSet(animalCategories); }
    public Set<String> getSkills() { return Collections.unmodifiableSet(skills); }
    public Set<Equipment> getEquipment() { return Collections.unmodifiableSet(equipment); }
    public int getMaxSimultaneousIncidents() { return maxSimultaneousIncidents; }
    public synchronized TeamStatus getStatus() { return status; }
    public synchronized int getCurrentLoad() { return currentLoad; }

    public boolean canHandle(AnimalType type) { return animalCategories.contains(type); }
    public boolean hasSkills(Set<String> required) { return skills.containsAll(required); }
    public boolean hasEquipment(Set<Equipment> required) { return equipment.containsAll(required); }

    /** Available means: marked available and still below its maximum workload. */
    public synchronized boolean isAvailable() {
        return status == TeamStatus.AVAILABLE && currentLoad < maxSimultaneousIncidents;
    }

    /** Takes on one more incident. Atomic check-and-increment. */
    public synchronized void assignIncident() throws AssignmentException {
        if (status == TeamStatus.UNAVAILABLE) {
            throw new AssignmentException(ErrorType.TEAM_UNAVAILABLE, "Team " + getId() + " is marked Unavailable.");
        }
        if (currentLoad >= maxSimultaneousIncidents) {
            throw new AssignmentException(ErrorType.TEAM_UNAVAILABLE, "Team " + getId() + " has reached its maximum of "
                    + maxSimultaneousIncidents + " simultaneous incident(s).");
        }
        currentLoad++;
        refreshStatus();
    }

    /** Frees one slot when an incident is completed. */
    public synchronized void releaseIncident() {
        if (currentLoad > 0) currentLoad--;
        refreshStatus();
    }

    public synchronized void setCurrentLoad(int load) {
        this.currentLoad = Math.max(0, load);
        refreshStatus();
    }

    public synchronized void setStatus(TeamStatus newStatus) {
        this.status = newStatus;
        refreshStatus();
    }

    /** Keeps AVAILABLE/ASSIGNED consistent with the workload; UNAVAILABLE is only changed explicitly. */
    public final synchronized void refreshStatus() {
        if (status != TeamStatus.UNAVAILABLE) {
            status = currentLoad >= maxSimultaneousIncidents ? TeamStatus.ASSIGNED : TeamStatus.AVAILABLE;
        }
    }

    @Override public String toString() {
        return String.format("%s %-22s [%s, load %d/%d] skills=%s equipment=%s", getId(), getName(),
                getStatus(), getCurrentLoad(), maxSimultaneousIncidents, skills, Equipment.join(equipment, ", "));
    }
}
