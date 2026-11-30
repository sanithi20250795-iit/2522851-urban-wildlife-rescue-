import java.util.Locale;

public class PriorityCalculator {
    private final int criticalThreshold;
    private final int highThreshold;
    private final int mediumThreshold;

    public PriorityCalculator() { this(70, 50, 30); }
    public PriorityCalculator(int critical, int high, int medium) {
        this.criticalThreshold = critical; this.highThreshold = high; this.mediumThreshold = medium;
    }

    /** condition weight + danger(30) + animals(4 each, max 5) + location risk + animal base risk, capped at 100. */
    public int calculateScore(RescueIncident i) {
        int score;
        switch (i.getAnimal().getCondition()) {
            case INJURED:   score = 30; break;
            case TRAPPED:   score = 25; break;
            case ABANDONED: score = 15; break;
            default:        score = 10;
        }
        if (i.isImmediateDanger()) score += 30;
        score += Math.min(i.getNumberOfAnimals(), 5) * 4;
        score += locationRisk(i.getLocation());
        score += i.getAnimal().getBaseRiskScore();
        return Math.min(score, 100);
    }

    public PriorityLevel determineLevel(int score) {
        if (score >= criticalThreshold) return PriorityLevel.CRITICAL;
        if (score >= highThreshold) return PriorityLevel.HIGH;
        if (score >= mediumThreshold) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }

    public void assess(RescueIncident i) {
        int s = calculateScore(i);
        i.setPriority(s, determineLevel(s));
    }

    private int locationRisk(String location) {
        String l = location.toLowerCase(Locale.ROOT);
        int risk = 0;
        if (has(l, "fire", "construction", "factory")) risk = 15;
        if (has(l, "road", "highway", "street", "junction", "railway")) risk = Math.max(risk, 12);
        if (has(l, "river", "canal", "lake", "drain", "water")) risk = Math.max(risk, 12);
        if (has(l, "roof", "tree", "cliff", "bridge", "pole")) risk = Math.max(risk, 10);
        return risk;
    }
    private boolean has(String s, String... keys) { for (String k : keys) if (s.contains(k)) return true; return false; }
}
