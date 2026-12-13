package wildliferescue.service;

import wildliferescue.exception.ValidationException;
import wildliferescue.enums.EnvironmentRisk;
import wildliferescue.enums.Priority;
import wildliferescue.model.RescueIncident;

public class PriorityCalculator {
    public static final int DANGER_POINTS = 35;
    public static final int MAX_ANIMALS_COUNTED = 10;
    public static final int POINTS_PER_ANIMAL = 2;

    // Calculates the priority score using incident details.
    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getWeight();

        if (incident.isImmediateDanger()) {
            score += DANGER_POINTS;
        }

        score += Math.min(incident.getAnimal().getCount(), MAX_ANIMALS_COUNTED)
                * POINTS_PER_ANIMAL;

        score += EnvironmentRisk.fromLocation(incident.getLocation()).getPoints();
        score += incident.getAnimal().getBaseUrgency();

        return score;
    }

    // Updates the incident with its calculated priority.
    public void assess(RescueIncident incident) throws ValidationException {
        int score = calculateScore(incident);
        incident.setPriority(score, Priority.fromScore(score));
    }
}