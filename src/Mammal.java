public class Mammal extends Animal {
    private final boolean largeAnimal;
    public Mammal(String species, AnimalCondition c, boolean largeAnimal) { super(species, c); this.largeAnimal = largeAnimal; }
    public boolean isLargeAnimal() { return largeAnimal; }
    @Override public AnimalCategory getCategory() { return AnimalCategory.MAMMAL; }
    @Override public int getBaseRiskScore() { return largeAnimal ? 15 : 10; }
    @Override public boolean getTraitFlag() { return largeAnimal; }
}
