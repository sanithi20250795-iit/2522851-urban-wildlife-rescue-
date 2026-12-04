package wildliferescue.model;

import wildliferescue.enums.AnimalType;

/** Any animal that is not a bird, mammal or reptile (e.g. a frog or a fish): one class covers them all. */
public class OtherAnimal extends Animal {
    public OtherAnimal(int count) { super(AnimalType.OTHER, count); }
    @Override public int getBaseUrgency() { return 5; }
    @Override public String getRequiredSkill() { return "general-handling"; }
}
