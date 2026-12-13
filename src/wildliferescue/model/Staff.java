package wildliferescue.model;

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
