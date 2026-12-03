package wildliferescue.model;

import wildliferescue.enums.AnimalType;

/** An amphibian. */
public class Amphibian extends Animal {
    public Amphibian(int count) { super(AnimalType.AMPHIBIAN, count); }
    @Override public int getBaseUrgency() { return 5; }
    @Override public String getRequiredSkill() { return "amphibian-handling"; }
}
