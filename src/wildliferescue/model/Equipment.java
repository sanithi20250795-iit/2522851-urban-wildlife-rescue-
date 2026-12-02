package wildliferescue.model;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** A piece of rescue equipment (e.g. "ladder", "animal carrier"). Names are case-insensitive. */
public final class Equipment implements Comparable<Equipment> {
    private final String name;

    public Equipment(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Equipment name must not be blank");
        }
        this.name = name.trim().toLowerCase(Locale.ROOT);
    }

    public String getName() { return name; }

    /** Splits a list separated by ';' or ',' into a sorted set of Equipment. Blank text gives an empty set. */
    public static Set<Equipment> parseList(String text) {
        Set<Equipment> result = new TreeSet<>();
        if (text == null) return result;
        for (String part : text.split("[;,]")) {
            if (!part.trim().isEmpty()) result.add(new Equipment(part));
        }
        return result;
    }

    /** Joins equipment names with the given delimiter. */
    public static String join(Set<Equipment> items, String delimiter) {
        StringBuilder sb = new StringBuilder();
        for (Equipment e : items) {
            if (sb.length() > 0) sb.append(delimiter);
            sb.append(e.name);
        }
        return sb.toString();
    }

    @Override public int compareTo(Equipment o) { return name.compareTo(o.name); }
    @Override public boolean equals(Object o) { return o instanceof Equipment && name.equals(((Equipment) o).name); }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public String toString() { return name; }
}
