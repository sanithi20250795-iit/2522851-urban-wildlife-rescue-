package wildliferescue.model;

/** Abstract organisation staff actor. Specialised by RescueCoordinator and RescueTeam (generalisation in the use case diagram). */
public abstract class Staff implements Actor {
    private final String id;
    private final String name;

    protected Staff(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    @Override public String getName() { return name; }
}
