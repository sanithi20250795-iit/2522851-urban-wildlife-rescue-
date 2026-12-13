package wildliferescue.model;

import wildliferescue.enums.AnimalType;

public abstract class Animal {
    private final AnimalType type;
    private final int count;

    protected Animal(AnimalType type, int count) {
        this.type = type;
        this.count = count;
    }

    public AnimalType getType() { return type; }
    public int getCount() { return count; }

    public abstract int getBaseUrgency();

    public abstract String getRequiredSkill();

    @Override public String toString() { return count + " x " + type; }
}
