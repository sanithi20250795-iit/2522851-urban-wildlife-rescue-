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

public class TeamMatcher {

    // Checks whether a team meets all incident requirements.
    public boolean isSuitable(RescueIncident incident, RescueTeam team) {
        return team.isAvailable()
                && team.canHandle(incident.getAnimal().getType())
                && team.hasSkills(incident.getRequiredSkills())
                && team.hasEquipment(incident.getRequiredEquipment());
    }

    // Returns suitable teams in ranking order.
    public List<TeamMatch> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<TeamMatch> matches = new ArrayList<>();

        for (RescueTeam team : teams) {
            if (isSuitable(incident, team)) {
                matches.add(new TeamMatch(team, score(team)));
            }
        }

        Collections.sort(matches);
        return matches;
    }

    private int score(RescueTeam team) {
        int freeSlots = team.getMaxSimultaneousIncidents() - team.getCurrentLoad();
        int specialisation = 5 - team.getAnimalCategories().size();

        return 50 + freeSlots * 10 + specialisation * 5;
    }

    // Checks assignment requirements and explains why an assignment cannot proceed.
    public void ensureAssignable(RescueIncident incident, RescueTeam team)
            throws AssignmentException {

        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            throw new AssignmentException(
                    ErrorType.TEAM_UNAVAILABLE,
                    "Team " + team.getId() + " is currently unavailable."
            );
        }

        if (team.getCurrentLoad() >= team.getMaxSimultaneousIncidents()) {
            throw new AssignmentException(
                    ErrorType.TEAM_UNAVAILABLE,
                    "Team " + team.getId() + " has reached its maximum workload ("
                            + team.getMaxSimultaneousIncidents() + ")."
            );
        }

        if (!team.canHandle(incident.getAnimal().getType())) {
            throw new AssignmentException(
                    ErrorType.TEAM_INCOMPATIBLE,
                    "Team " + team.getId() + " cannot handle "
                            + incident.getAnimal().getType() + " incidents."
            );
        }

        if (!team.hasSkills(incident.getRequiredSkills())) {
            throw new AssignmentException(
                    ErrorType.TEAM_INCOMPATIBLE,
                    "Team " + team.getId() + " does not have the required skills: "
                            + incident.getRequiredSkills() + "."
            );
        }

        if (!team.hasEquipment(incident.getRequiredEquipment())) {
            List<Equipment> missing = new ArrayList<>(incident.getRequiredEquipment());
            missing.removeAll(team.getEquipment());

            throw new AssignmentException(
                    ErrorType.MISSING_EQUIPMENT,
                    "Team " + team.getId() + " is missing required equipment: "
                            + missing + "."
            );
        }
    }
}