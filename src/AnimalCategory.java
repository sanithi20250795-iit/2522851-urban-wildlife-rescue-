public enum AnimalCategory {
    BIRD, MAMMAL, REPTILE;
    public static AnimalCategory parse(String s) throws InvalidDataException {
        if (s == null || s.isBlank()) throw new InvalidDataException("Animal type is required (bird, mammal, reptile).");
        try { return valueOf(s.trim().toUpperCase()); }
        catch (IllegalArgumentException e) {
            throw new InvalidDataException("Invalid animal type '" + s + "'. Use bird, mammal or reptile.");
        }
    }
}
