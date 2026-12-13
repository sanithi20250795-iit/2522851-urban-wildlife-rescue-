package wildliferescue.enums;

import java.util.Locale;

public enum EnvironmentRisk {
    LOW(0), MEDIUM(8), HIGH(15);

    // Location words used to identify environmental risk.
    private static final String[] HIGH_KEYWORDS = {"highway", "motorway", "expressway", "road", "railway", "rail",
            "rooftop", "roof", "river", "canal", "bridge", "construction", "power line", "electric"};
    private static final String[] MEDIUM_KEYWORDS = {"school", "market", "industrial", "warehouse", "drain",
            "pond", "car park", "parking", "station"};

    private final int points;
    EnvironmentRisk(int points) { this.points = points; }
    public int getPoints() { return points; }

    public static EnvironmentRisk fromLocation(String location) {
        String text = location == null ? "" : location.toLowerCase(Locale.ROOT);
        for (String k : HIGH_KEYWORDS) if (text.contains(k)) return HIGH;
        for (String k : MEDIUM_KEYWORDS) if (text.contains(k)) return MEDIUM;
        return LOW;
    }
}
