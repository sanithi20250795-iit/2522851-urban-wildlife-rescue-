package wildliferescue.model;

import wildliferescue.enums.AnimalType;

/** Abstract animal involved in an incident. Subclasses define urgency and the skill needed to rescue them. */
public abstract class Animal {
    private final AnimalType type;
    private final int count;

    protected Animal(AnimalType type, int count) {
        this.type = type;
        this.count = count;
    }

    public AnimalType getType() { return type; }
    public int getCount() { return count; }

    /** Extra urgency points (0-10) that depend on how fragile this kind of animal is. */
    public abstract int getBaseUrgency();

    /** Rescue skill a team needs to handle this kind of animal. */
    public abstract String getRequiredSkill();

    @Override public String toString() { return count + " x " + type; }
}
