public enum PriorityLevel {
    CRITICAL, HIGH, MEDIUM, LOW;
    public static PriorityLevel parse(String s) throws InvalidDataException {
        try { return valueOf(s.trim().toUpperCase()); }
        catch (RuntimeException e) { throw new InvalidDataException("Invalid priority level '" + s + "'."); }
    }
}
