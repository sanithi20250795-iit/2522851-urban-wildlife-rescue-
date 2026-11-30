public class Bird extends Animal {
    private final boolean canFly;
    public Bird(String species, AnimalCondition c, boolean canFly) { super(species, c); this.canFly = canFly; }
    public boolean canFly() { return canFly; }
    @Override public AnimalCategory getCategory() { return AnimalCategory.BIRD; }
    @Override public int getBaseRiskScore() { return 8; }
    @Override public boolean getTraitFlag() { return canFly; }
}
