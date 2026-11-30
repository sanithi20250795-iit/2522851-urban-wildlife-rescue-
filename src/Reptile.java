public class Reptile extends Animal {
    private final boolean venomous;
    public Reptile(String species, AnimalCondition c, boolean venomous) { super(species, c); this.venomous = venomous; }
    public boolean isVenomous() { return venomous; }
    @Override public AnimalCategory getCategory() { return AnimalCategory.REPTILE; }
    @Override public int getBaseRiskScore() { return venomous ? 12 : 6; }
    @Override public boolean getTraitFlag() { return venomous; }
}
