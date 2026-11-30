public class RescueCoordinator extends Person {
    private final String coordinatorId;
    private final IncidentManager manager;          // "operates" association

    public RescueCoordinator(String coordinatorId, String name, String phone, String email, IncidentManager manager) throws InvalidDataException {
        super(name, phone, email);
        this.coordinatorId = coordinatorId;
        this.manager = manager;
    }
    public String getCoordinatorId() { return coordinatorId; }
    @Override public String getRole() { return "Rescue Coordinator"; }

    public void registerTeam(String[] data) throws RescueException { manager.registerTeam(data); }
    public void assignTeam(String incidentId, String teamId) throws RescueException { manager.assignTeam(incidentId, teamId); }
    public void updateIncidentStatus(String incidentId, IncidentStatus s) throws RescueException { manager.updateStatus(incidentId, s); }
    public void generateReport() throws FileOperationException { manager.generateReport(); }
}
