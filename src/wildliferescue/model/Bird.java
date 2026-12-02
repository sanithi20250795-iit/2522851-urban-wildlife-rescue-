package wildliferescue.model;

/** A bird (fragile, high base urgency). */
public class Bird extends Animal {
    public Bird(int count) { super(AnimalType.BIRD, count); }
    @Override public int getBaseUrgency() { return 8; }
    @Override public String getRequiredSkill() { return "bird-handling"; }
}
