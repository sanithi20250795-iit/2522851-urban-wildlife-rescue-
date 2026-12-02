package wildliferescue.enums;

import java.util.Locale;

/** Environmental risk of the incident location; adds points to the priority score. */
public enum EnvironmentRisk {
    LOW(0), MEDIUM(8), HIGH(15);

    private static final String[] HIGH_KEYWORDS = {"highway", "motorway", "expressway", "road", "railway", "rail",
            "rooftop", "roof", "river", "canal", "bridge", "construction", "power line", "electric"};
    private static final String[] MEDIUM_KEYWORDS = {"school", "market", "industrial", "warehouse", "drain",
            "pond", "car park", "parking", "station"};

    private final int points;
    EnvironmentRisk(int points) { this.points = points; }
    public int getPoints() { return points; }

    /** Simple keyword based classification of the free-text location. */
    public static EnvironmentRisk fromLocation(String location) {
        String text = location == null ? "" : location.toLowerCase(Locale.ROOT);
        for (String k : HIGH_KEYWORDS) if (text.contains(k)) return HIGH;
        for (String k : MEDIUM_KEYWORDS) if (text.contains(k)) return MEDIUM;
        return LOW;
    }
}
