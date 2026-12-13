package wildliferescue.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import wildliferescue.exception.DataFileException;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.io.FileManager;
import wildliferescue.io.LoadResult;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.validation.CoordinatorValidator;

public class CoordinatorRegistry {
    private final Map<String, RescueCoordinator> coordinators = new ConcurrentHashMap<>();

    // Standardizes coordinator IDs for lookup.
    private static String key(String id) {
        return id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
    }

    // Finds a coordinator by ID.
    public RescueCoordinator find(String id) {
        return coordinators.get(key(id));
    }

    // Validates and registers a new coordinator.
    public void register(RescueCoordinator c) throws WildlifeRescueException {
        CoordinatorValidator.validate(c);

        if (coordinators.putIfAbsent(key(c.getId()), c) != null) {
            throw new ValidationException(
                    ErrorType.INVALID_COORDINATOR,
                    "Coordinator ID " + c.getId() + " is already registered."
            );
        }
    }

    // Generates the next available coordinator ID.
    public synchronized String nextId() throws ValidationException {
        int max = 0;

        for (String id : coordinators.keySet()) {
            try {
                max = Math.max(max, Integer.parseInt(id.substring(2)));
            } catch (NumberFormatException | StringIndexOutOfBoundsException ignored) {
            }
        }

        if (max >= 999) {
            throw new ValidationException(
                    ErrorType.INVALID_COORDINATOR,
                    "No more coordinator IDs are available. RC999 has been reached."
            );
        }

        return String.format("RC%03d", max + 1);
    }

    // Creates and registers a coordinator in one step.
    public synchronized RescueCoordinator registerNew(
            String name, String email, String phone, String password
    ) throws WildlifeRescueException {
        RescueCoordinator c = new RescueCoordinator(nextId(), name, email, phone, password);
        register(c);
        return c;
    }

    // Checks the coordinator ID and password.
    public RescueCoordinator authenticate(String id, String password) {
        RescueCoordinator c = find(id);
        return c != null && c.hasPassword() && c.getPassword().equals(password) ? c : null;
    }

    // Updates the password of an existing coordinator.
    public synchronized RescueCoordinator setPassword(String id, String password)
            throws ValidationException {
        RescueCoordinator old = find(id);

        if (old == null) {
            throw new ValidationException(
                    ErrorType.INVALID_COORDINATOR,
                    "Coordinator " + id + " is not registered."
            );
        }

        RescueCoordinator updated = new RescueCoordinator(
                old.getId(), old.getName(), old.getEmail(), old.getPhone(), password
        );

        coordinators.put(key(id), updated);
        return updated;
    }

    public List<RescueCoordinator> getAll() {
        List<RescueCoordinator> list = new ArrayList<>(coordinators.values());
        list.sort((a, b) -> a.getId().compareTo(b.getId()));
        return list;
    }

    // Loads coordinators from the file.
    public List<String> load(FileManager files, Path file) throws DataFileException {
        List<String> notes = new ArrayList<>();

        if (!Files.exists(file)) {
            return notes;
        }

        LoadResult<RescueCoordinator> result = files.loadCoordinators(file);
        notes.addAll(result.getErrors());

        for (RescueCoordinator c : result.getItems()) {
            try {
                register(c);
            } catch (WildlifeRescueException e) {
                notes.add("Coordinator " + c.getId() + ": " + e.getMessage());
            }
        }

        return notes;
    }

    public void save(FileManager files, Path file) throws DataFileException {
        files.saveCoordinators(getAll(), file);
    }
}