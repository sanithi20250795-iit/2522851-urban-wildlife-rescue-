
package wildliferescue.io;

import java.util.ArrayList;
import java.util.List;

// Stores successfully loaded items and rejected-row messages.
public class LoadResult<T> {

    private final List<T> items = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    // Adds a successfully loaded item.
    void addItem(T item) {
        items.add(item);
    }

    // Records an error for a rejected row.
    void addError(String error) {
        errors.add(error);
    }

    public List<T> getItems() {
        return items;
    }

    public List<String> getErrors() {
        return errors;
    }
}
