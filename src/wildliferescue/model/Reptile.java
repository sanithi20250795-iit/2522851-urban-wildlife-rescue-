package wildliferescue.model;

import wildliferescue.enums.AnimalType;

/** A reptile (lower base urgency). */
public class Reptile extends Animal {
    public Reptile(int count) { super(AnimalType.REPTILE, count); }
    @Override public int getBaseUrgency() { return 4; }
    @Override public String getRequiredSkill() { return "reptile-handling"; }
}
