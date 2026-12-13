package wildliferescue.model;

import wildliferescue.enums.AnimalType;

public class OtherAnimal extends Animal {
    public OtherAnimal(int count) { super(AnimalType.OTHER, count); }
    @Override public int getBaseUrgency() { return 5; }
    @Override public String getRequiredSkill() { return "general-handling"; }
}
