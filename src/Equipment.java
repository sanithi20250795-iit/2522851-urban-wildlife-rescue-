import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Equipment {
    private final String equipmentId;
    private final String name;
    private final int quantity;

    public Equipment(String equipmentId, String name, int quantity) throws InvalidDataException {
        if (name == null || name.isBlank()) throw new InvalidDataException("Equipment name is required.");
        if (quantity < 0) throw new InvalidDataException("Equipment quantity cannot be negative: " + name);
        this.equipmentId = equipmentId;
        this.name = name.trim().toLowerCase(Locale.ROOT);
        this.quantity = quantity;
    }
    public String getEquipmentId() { return equipmentId; }
    public String getName() { return name; }
    public int getQuantity() { return quantity; }
    public boolean isAvailable() { return quantity > 0; }

    /** Parses "name:qty;name:qty" (qty optional, default 1). */
    public static List<Equipment> parseList(String text, String idPrefix) throws InvalidDataException {
        List<Equipment> list = new ArrayList<>();
        if (text == null) return list;
        int n = 1;
        for (String part : text.split(";")) {
            if (part.isBlank()) continue;
            String nm = part; int q = 1;
            int c = part.lastIndexOf(':');
            if (c >= 0) {
                nm = part.substring(0, c);
                try { q = Integer.parseInt(part.substring(c + 1).trim()); }
                catch (NumberFormatException e) { throw new InvalidDataException("Invalid equipment quantity in '" + part + "'."); }
            }
            list.add(new Equipment(idPrefix + "-" + n++, nm, q));
        }
        return list;
    }
    public String toCsvToken() { return name + ":" + quantity; }
    @Override public String toString() { return name + " x" + quantity; }
}
