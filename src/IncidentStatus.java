public enum IncidentStatus {
    REPORTED, PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;
    public static IncidentStatus parse(String s) throws InvalidDataException {
        try { return valueOf(s.trim().toUpperCase().replace(' ', '_')); }
        catch (RuntimeException e) { throw new InvalidDataException("Invalid incident status '" + s + "'."); }
    }
}
