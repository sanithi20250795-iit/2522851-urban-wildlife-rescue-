public abstract class Person {
    private final String name;
    private final String phone;
    private final String email;

    protected Person(String name, String phone, String email) throws InvalidDataException {
        if (name == null || name.isBlank()) throw new InvalidDataException("Name is required.");
        this.name = name.trim();
        this.phone = phone == null ? "" : phone.trim();
        this.email = email == null ? "" : email.trim();
    }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public abstract String getRole();
    @Override public String toString() { return name + " (" + getRole() + ", " + phone + (email.isEmpty() ? "" : ", " + email) + ")"; }
}
