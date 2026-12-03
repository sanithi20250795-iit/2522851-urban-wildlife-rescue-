package wildliferescue.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import wildliferescue.exception.AssignmentException;
import wildliferescue.exception.ErrorType;
import wildliferescue.model.Equipment;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.enums.TeamStatus;

/** "Search available teams" use case: filters and ranks teams for an incident. */
public class TeamMatcher {

    /** A team is suitable if available, compatible with the animal, skilled and equipped. */
    public boolean isSuitable(RescueIncident incident, RescueTeam team) {
        return team.isAvailable()
                && team.canHandle(incident.getAnimal().getType())
                && team.hasSkills(incident.getRequiredSkills())
                && team.hasEquipment(incident.getRequiredEquipment());
    }

    /** Suitable teams, best first. Less loaded and more specialised teams score higher. */
    public List<TeamMatch> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<TeamMatch> matches = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(incident, team)) matches.add(new TeamMatch(team, score(team)));
        }
        Collections.sort(matches);
        return matches;
    }

    private int score(RescueTeam team) {
        int freeSlots = team.getMaxSimultaneousIncidents() - team.getCurrentLoad();
        int specialisation = 5 - team.getAnimalCategories().size();
        return 50 + freeSlots * 10 + specialisation * 5;
    }

    /** Throws the specific exception explaining why the team cannot take the incident. */
    public void ensureAssignable(RescueIncident incident, RescueTeam team)
            throws AssignmentException {
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            throw new AssignmentException(ErrorType.TEAM_UNAVAILABLE, "Team " + team.getId() + " is marked Unavailable.");
        }
        if (team.getCurrentLoad() >= team.getMaxSimultaneousIncidents()) {
            throw new AssignmentException(ErrorType.TEAM_UNAVAILABLE, "Team " + team.getId() + " has reached its maximum workload ("
                    + team.getMaxSimultaneousIncidents() + ").");
        }
        if (!team.canHandle(incident.getAnimal().getType())) {
            throw new AssignmentException(ErrorType.TEAM_INCOMPATIBLE, "Team " + team.getId() + " does not handle "
                    + incident.getAnimal().getType() + " incidents.");
        }
        if (!team.hasSkills(incident.getRequiredSkills())) {
            throw new AssignmentException(ErrorType.TEAM_INCOMPATIBLE, "Team " + team.getId() + " lacks required skills " + incident.getRequiredSkills() + ".");
        }
        if (!team.hasEquipment(incident.getRequiredEquipment())) {
            List<Equipment> missing = new ArrayList<>(incident.getRequiredEquipment());
            missing.removeAll(team.getEquipment());
            throw new AssignmentException(ErrorType.MISSING_EQUIPMENT, "Team " + team.getId() + " lacks required equipment: " + missing + ".");
        }
    }
}
