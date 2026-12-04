package wildliferescue.service;

import wildliferescue.exception.*;
import wildliferescue.model.StaffMember;
import wildliferescue.validation.IncidentValidator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

/** Registered staff members (ID format STxxx), loaded from / saved to staff.csv. */
public class StaffRegistry {
    private static final Pattern ID = Pattern.compile("^ST\\d{3}$");
    private static final String HEADER = "staffId,name,email,phone";
    private final Map<String, StaffMember> members = new TreeMap<>();
    private final Path file;

    public StaffRegistry(Path file) { this.file = file; }

    public static String validateId(String id) throws ValidationException {
        if (id == null || id.trim().isEmpty()) throw new ValidationException(ErrorType.INVALID_STAFF, "Staff ID is required.");
        String t = id.trim().toUpperCase(Locale.ROOT);
        if (!ID.matcher(t).matches())
            throw new ValidationException(ErrorType.INVALID_STAFF, "Invalid staff ID '" + id.trim() + "'. Use the format STXXX, e.g. ST001.");
        return t;
    }

    public synchronized StaffMember find(String id) {
        return id == null ? null : members.get(id.trim().toUpperCase(Locale.ROOT));
    }

    public synchronized StaffMember registerNew(String name, String email, String phone) throws WildlifeRescueException {
        IncidentValidator.validateName(name);
        IncidentValidator.validateEmail(email);
        IncidentValidator.validatePhone(phone);
        int max = 0;
        for (String id : members.keySet()) max = Math.max(max, Integer.parseInt(id.substring(2)));
        if (max >= 999) throw new ValidationException(ErrorType.INVALID_STAFF, "No more staff IDs are available (ST999 reached).");
        StaffMember m = new StaffMember(String.format("ST%03d", max + 1), name.trim(), email.trim(), phone.trim());
        members.put(m.getId(), m);
        return m;
    }

    public synchronized List<String> load() throws DataFileException {
        List<String> notes = new ArrayList<>();
        if (!Files.exists(file)) return notes;
        List<String> lines;
        try { lines = Files.readAllLines(file, StandardCharsets.UTF_8); }
        catch (IOException e) { throw new DataFileException(ErrorType.FILE_ERROR, "Cannot read " + file + ": " + e.getMessage(), e); }
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) continue;
            try {
                String[] c = lines.get(i).split(",", -1);
                if (c.length != 4) throw new DataFileException(ErrorType.INVALID_CSV, "expected 4 columns but found " + c.length);
                String id = validateId(c[0]);
                if (members.containsKey(id)) throw new DataFileException(ErrorType.INVALID_CSV, "duplicate staff ID " + id);
                members.put(id, new StaffMember(id, IncidentValidator.validateName(c[1]),
                        IncidentValidator.validateEmail(c[2]), IncidentValidator.validatePhone(c[3])));
            } catch (WildlifeRescueException e) {
                notes.add(file.getFileName() + " line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return notes;
    }

    public synchronized void save() throws DataFileException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (StaffMember m : members.values())
            lines.add(m.getId() + "," + m.getName() + "," + m.getEmail() + "," + m.getPhone());
        try { Files.write(file, lines, StandardCharsets.UTF_8); }
        catch (IOException e) { throw new DataFileException(ErrorType.FILE_ERROR, "Cannot write " + file + ": " + e.getMessage(), e); }
    }
}