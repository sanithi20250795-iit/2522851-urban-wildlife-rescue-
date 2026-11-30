import java.util.*;

public class TeamMatcher {
    private final int maxResults;
    public TeamMatcher() { this(5); }
    public TeamMatcher(int maxResults) { this.maxResults = maxResults; }

    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> ok = new ArrayList<>();
        for (RescueTeam t : teams) {
            try { checkEligibility(t, incident); ok.add(t); } catch (TeamNotEligibleException ignored) { /* not suitable */ }
        }
        ok.sort(Comparator.comparingInt((RescueTeam t) -> calculateMatchScore(t, incident)).reversed().thenComparing(RescueTeam::getTeamId));
        return ok.size() > maxResults ? new ArrayList<>(ok.subList(0, maxResults)) : ok;
    }
    public void checkEligibility(RescueTeam t, RescueIncident i) throws TeamNotEligibleException {
        if (!t.isAvailable())
            throw new TeamNotEligibleException("Team " + t.getTeamId() + " is not available (" + t.getStatus() + ", workload "
                    + t.getCurrentWorkload() + "/" + t.getMaxSimultaneousIncidents() + ").");
        if (!t.canHandle(i.getAnimal()))
            throw new TeamNotEligibleException("Team " + t.getTeamId() + " does not handle " + i.getAnimal().getCategory() + ".");
        if (!t.hasEquipment(i.getRequiredEquipment())) {
            List<String> missing = new ArrayList<>();
            for (Equipment r : i.getRequiredEquipment()) if (!t.hasEquipment(List.of(r))) missing.add(r.getName());
            throw new TeamNotEligibleException("Team " + t.getTeamId() + " lacks required equipment: " + missing);
        }
        for (String skill : requiredSkills(i))
            if (!t.hasSkill(skill)) throw new TeamNotEligibleException("Team " + t.getTeamId() + " lacks required skill: " + skill);
    }

    static List<String> requiredSkills(RescueIncident i) {
        List<String> s = new ArrayList<>();
        String loc = i.getLocation().toLowerCase(Locale.ROOT);
        if (loc.contains("roof") || loc.contains("tree") || loc.contains("cliff") || loc.contains("pole") || loc.contains("bridge")) s.add("climbing");
        if (loc.contains("river") || loc.contains("canal") || loc.contains("lake") || loc.contains("drain")) s.add("water rescue");
        if (i.getAnimal() instanceof Reptile && ((Reptile) i.getAnimal()).isVenomous()) s.add("snake handling");
        return s;
    }

    private int calculateMatchScore(RescueTeam t, RescueIncident i) {
        return 100 - 25 * t.getCurrentWorkload() + 5 * requiredSkills(i).size();
    }
}
