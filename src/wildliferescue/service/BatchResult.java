package wildliferescue.service;

import java.util.ArrayList;
import java.util.List;
import wildliferescue.model.RescueIncident;

public class BatchResult {
    private final List<RescueIncident> created = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<String> threadLog = new ArrayList<>();

    // Stores a created incident and its processing thread.
    void addCreated(RescueIncident incident, String threadName) {
        created.add(incident);
        threadLog.add(incident.getIncidentId() + " processed by " + threadName);
    }

    // Stores an error message.
    void addError(String message) {
        errors.add(message);
    }

    public List<RescueIncident> getCreated() {
        return created;
    }

    public List<String> getErrors() {
        return errors;
    }

    public List<String> getThreadLog() {
        return threadLog;
    }
}