package wildliferescue.service;

import wildliferescue.exception.ValidationException;
import wildliferescue.model.EnvironmentRisk;
import wildliferescue.model.Priority;
import wildliferescue.model.RescueIncident;

/**
 * "Assess incident priority" use case.
 * score = condition weight + immediate danger + animal count + location risk + animal base urgency.
 * Stateless, so it is safe to call from many threads at once.
 */
public class PriorityCalculator {
    public static final int DANGER_POINTS = 35;
    public static final int MAX_ANIMALS_COUNTED = 10;
    public static final int POINTS_PER_ANIMAL = 2;

    public int calculateScore(RescueIncident incident) {
        int score = incident.getCondition().getWeight();
        if (incident.isImmediateDanger()) score += DANGER_POINTS;
        score += Math.min(incident.getAnimal().getCount(), MAX_ANIMALS_COUNTED) * POINTS_PER_ANIMAL;
        score += EnvironmentRisk.fromLocation(incident.getLocation()).getPoints();
        score += incident.getAnimal().getBaseUrgency();
        return score;
    }

    /** Calculates and stores the score and category on the incident. */
    public void assess(RescueIncident incident) throws ValidationException {
        int score = calculateScore(incident);
        incident.setPriority(score, Priority.fromScore(score));
    }
}
