package wildliferescue.enums;

public enum Action {
    // Display names for the available system actions.
    REPORT_INCIDENT("Report incident"),
    VIEW_INCIDENT("View incidents"),
    ASSIGN_TEAM("Assign rescue team"),
    UPDATE_STATUS("Update incident status"),
    REGISTER_TEAM("Register rescue team"),
    GENERATE_REPORT("Generate rescue report"),
    CONCURRENT_PROCESSING("Run concurrent processing demo");

    private final String label;
    Action(String label) { this.label = label; }
    public String getLabel() { return label; }
}
