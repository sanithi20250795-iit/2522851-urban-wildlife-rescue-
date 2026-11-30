public enum AnimalCondition {
    INJURED, TRAPPED, DISPLACED, ABANDONED;
    public static AnimalCondition parse(String s) throws InvalidDataException {
        if (s == null || s.isBlank()) throw new InvalidDataException("Animal condition is required.");
        try { return valueOf(s.trim().toUpperCase()); }
        catch (IllegalArgumentException e) {
            throw new InvalidDataException("Invalid condition '" + s + "'. Use injured, trapped, displaced or abandoned.");
        }
    }
}
