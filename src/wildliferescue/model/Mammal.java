package wildliferescue.model;

import wildliferescue.enums.AnimalType;

/** A mammal. */
public class Mammal extends Animal {
    public Mammal(int count) { super(AnimalType.MAMMAL, count); }
    @Override public int getBaseUrgency() { return 6; }
    @Override public String getRequiredSkill() { return "mammal-handling"; }
}
