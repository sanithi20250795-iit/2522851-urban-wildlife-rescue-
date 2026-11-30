import java.util.*;

public class RescueTeam {
    private final String teamId;
    private final List<String> members;
    private final List<AnimalCategory> animalCategories;
    private final List<String> rescueSkills;
    private final List<Equipment> equipment;           // "equipment" 0..*
    private TeamStatus status;
    private final int maxSimultaneousIncidents;
    private int currentWorkload;

    public RescueTeam(String teamId, List<String> members, List<AnimalCategory> animalCategories, List<String> rescueSkills,
                      List<Equipment> equipment, TeamStatus status, int maxSimultaneousIncidents, int currentWorkload) throws InvalidDataException {
        if (teamId == null || teamId.isBlank()) throw new InvalidDataException("Team ID is required.");
        if (members == null || members.isEmpty()) throw new InvalidDataException("Team " + teamId + " needs at least one member.");
        if (animalCategories == null || animalCategories.isEmpty()) throw new InvalidDataException("Team " + teamId + " must handle at least one animal category.");
        if (maxSimultaneousIncidents < 1) throw new InvalidDataException("Team " + teamId + ": max simultaneous incidents must be >= 1.");
        if (currentWorkload < 0 || currentWorkload > maxSimultaneousIncidents) throw new InvalidDataException("Team " + teamId + ": invalid current workload " + currentWorkload + ".");
        this.teamId = teamId.trim().toUpperCase();
        this.members = new ArrayList<>(members);
        this.animalCategories = new ArrayList<>(animalCategories);
        this.rescueSkills = new ArrayList<>();
        for (String s : rescueSkills) if (!s.isBlank()) this.rescueSkills.add(s.trim().toLowerCase());
        this.equipment = new ArrayList<>(equipment);
        this.status = status == null ? TeamStatus.AVAILABLE : status;
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.currentWorkload = currentWorkload;
    }

    public String getTeamId() { return teamId; }
    public List<String> getMembers() { return Collections.unmodifiableList(members); }
    public List<AnimalCategory> getAnimalCategories() { return Collections.unmodifiableList(animalCategories); }
    public List<String> getRescueSkills() { return Collections.unmodifiableList(rescueSkills); }
    public List<Equipment> getEquipment() { return Collections.unmodifiableList(equipment); }
    public synchronized TeamStatus getStatus() { return status; }
    public int getMaxSimultaneousIncidents() { return maxSimultaneousIncidents; }
    public synchronized int getCurrentWorkload() { return currentWorkload; }

    public synchronized boolean isAvailable() { return status != TeamStatus.UNAVAILABLE && currentWorkload < maxSimultaneousIncidents; }
    public boolean canHandle(Animal a) { return animalCategories.contains(a.getCategory()); }
    public boolean hasSkill(String skill) { return rescueSkills.contains(skill.toLowerCase()); }

    /** True when every required item is held by the team with quantity > 0. */
    public boolean hasEquipment(List<Equipment> required) {
        for (Equipment r : required) {
            boolean found = false;
            for (Equipment e : equipment) if (e.getName().equals(r.getName()) && e.isAvailable()) { found = true; break; }
            if (!found) return false;
        }
        return true;
    }

    public synchronized void assignIncident(RescueIncident incident) {
        if (!isAvailable()) throw new IllegalStateException("Team " + teamId + " is not available.");
        currentWorkload++;
        if (currentWorkload >= maxSimultaneousIncidents) status = TeamStatus.ASSIGNED;
    }

    public synchronized void completeIncident() {
        if (currentWorkload > 0) currentWorkload--;
        if (status == TeamStatus.ASSIGNED && currentWorkload < maxSimultaneousIncidents) status = TeamStatus.AVAILABLE;
    }

    public String toCsvString() {
        StringBuilder eq = new StringBuilder();
        for (Equipment e : equipment) { if (eq.length() > 0) eq.append(';'); eq.append(e.toCsvToken()); }
        List<String> cats = new ArrayList<>();
        for (AnimalCategory c : animalCategories) cats.add(c.name());
        return FileManager.csv(teamId, String.join(";", members), String.join(";", cats), String.join(";", rescueSkills),
                eq.toString(), getStatus().name(), String.valueOf(maxSimultaneousIncidents), String.valueOf(getCurrentWorkload()));
    }

    @Override public String toString() {
        return String.format("%s | members=%s | handles=%s | skills=%s | equipment=%s | %s | load %d/%d", teamId, members,
                animalCategories, rescueSkills, equipment, getStatus(), getCurrentWorkload(), maxSimultaneousIncidents);
    }
}
