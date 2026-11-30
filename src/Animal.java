public abstract class Animal {
    private final String species;
    private final AnimalCondition condition;

    protected Animal(String species, AnimalCondition condition) {
        this.species = (species == null || species.isBlank()) ? "unknown" : species.trim();
        this.condition = condition;
    }
    public String getSpecies() { return species; }
    public AnimalCondition getCondition() { return condition; }
    public abstract AnimalCategory getCategory();
    public abstract int getBaseRiskScore();
    public abstract boolean getTraitFlag();

    public static Animal create(String category, String species, String condition, String trait) throws InvalidDataException {
        AnimalCategory cat = AnimalCategory.parse(category);
        AnimalCondition cond = AnimalCondition.parse(condition);
        String t = trait == null ? "" : trait.trim().toLowerCase();
        boolean flag;
        if (t.isEmpty()) flag = (cat == AnimalCategory.BIRD);            // birds can fly by default
        else if (t.equals("yes") || t.equals("true") || t.equals("y")) flag = true;
        else if (t.equals("no") || t.equals("false") || t.equals("n")) flag = false;
        else throw new InvalidDataException("Animal trait must be yes/no but was '" + trait + "'.");
        switch (cat) {
            case BIRD:   return new Bird(species, cond, flag);
            case MAMMAL: return new Mammal(species, cond, flag);
            default:     return new Reptile(species, cond, flag);
        }
    }
    @Override public String toString() { return species + " (" + getCategory() + ", " + condition + ")"; }
}
