import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public class FileManager {
    static final String INCIDENT_HEADER = "incidentId,animalCategory,species,condition,animalTrait,numberOfAnimals,location,immediateDanger,"
            + "requiredEquipment,reporterName,reporterPhone,reporterEmail,staffMember,reportedAt,priorityScore,priorityLevel,status,assignedTeamId";
    static final String TEAM_HEADER = "teamId,members,animalCategories,rescueSkills,equipment,status,maxSimultaneousIncidents,currentWorkload";

    private final String incidentFilePath;
    private final String teamFilePath;
    private final String reportFilePath;
    private final List<String> warnings = new ArrayList<>();     // skipped/invalid rows from the last loads

    public FileManager(String incidentFilePath, String teamFilePath, String reportFilePath) {
        this.incidentFilePath = incidentFilePath; this.teamFilePath = teamFilePath; this.reportFilePath = reportFilePath;
    }
    public FileManager() { this("data/incidents.csv", "data/teams.csv", "data/rescue_report.txt"); }
    public List<String> getWarnings() { return warnings; }

    public List<RescueIncident> loadIncidents() throws FileOperationException {
        List<RescueIncident> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Row r : readRows(incidentFilePath)) {
            try {
                String[] f = r.fields;
                if (f.length < 18) throw new InvalidDataException("expected 18 columns but found " + f.length);
                String id = f[0].trim();
                if (id.isEmpty()) throw new InvalidDataException("missing incident ID");
                if (!seen.add(id)) throw new DuplicateIncidentException("duplicate incident ID " + id);
                Animal animal = Animal.create(f[1], f[2], f[3], f[4]);
                Reporter rep = new Reporter("REP-" + Math.abs((f[9] + f[10] + f[11]).hashCode() % 100000), f[9], f[10], f[11], yesNo(f[12]));
                RescueIncident inc = new RescueIncident(id, animal, f[6], toInt(f[5], "numberOfAnimals"), yesNo(f[7]),
                        Equipment.parseList(f[8], "REQ-" + id), rep, LocalDateTime.parse(f[13].trim()));
                int score = toInt(f[14], "priorityScore");
                if (score < 0 || score > 100) throw new InvalidDataException("invalid priority score " + score);
                inc.setPriority(score, PriorityLevel.parse(f[15]));
                inc.updateStatus(IncidentStatus.parse(f[16]));
                if (!f[17].isBlank()) inc.setAssignedTeamId(f[17].trim().toUpperCase());
                rep.addReportedIncident(inc);
                list.add(inc);
            } catch (RescueException | RuntimeException e) {
                warnings.add(Paths.get(incidentFilePath).getFileName() + " line " + r.lineNo + ": " + e.getMessage());
            }
        }
        return list;
    }

    public List<RescueTeam> loadTeams() throws FileOperationException {
        List<RescueTeam> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Row r : readRows(teamFilePath)) {
            try {
                String[] f = r.fields;
                if (f.length < 8) throw new InvalidDataException("expected 8 columns but found " + f.length);
                List<AnimalCategory> cats = new ArrayList<>();
                for (String c : split(f[2])) cats.add(AnimalCategory.parse(c));
                RescueTeam t = new RescueTeam(f[0], split(f[1]), cats, split(f[3]), Equipment.parseList(f[4], "EQ-" + f[0].trim().toUpperCase()),
                        TeamStatus.parse(f[5]), toInt(f[6], "maxSimultaneousIncidents"), toInt(f[7], "currentWorkload"));
                if (!seen.add(t.getTeamId())) throw new InvalidDataException("duplicate team ID " + t.getTeamId());
                list.add(t);
            } catch (RescueException | RuntimeException e) {
                warnings.add(Paths.get(teamFilePath).getFileName() + " line " + r.lineNo + ": " + e.getMessage());
            }
        }
        return list;
    }

    public void saveIncidents(List<RescueIncident> incidents) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) lines.add(i.toCsvString());
        write(incidentFilePath, lines);
    }

    public void saveTeams(List<RescueTeam> teams) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) lines.add(t.toCsvString());
        write(teamFilePath, lines);
    }

    public void writeReport(String report) throws FileOperationException { write(reportFilePath, Arrays.asList(report.split("\n"))); }

    private static class Row { int lineNo; String[] fields; }

    private List<Row> readRows(String path) throws FileOperationException {
        Path p = Paths.get(path);
        if (!Files.exists(p)) throw new FileOperationException("File not found: " + path);
        List<Row> rows = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            String line; int n = 0;
            while ((line = br.readLine()) != null) {
                n++;
                if (n == 1 || line.isBlank()) continue;
                try { Row r = new Row(); r.lineNo = n; r.fields = parseLine(line); rows.add(r); }
                catch (IllegalArgumentException e) { warnings.add(p.getFileName() + " line " + n + ": " + e.getMessage()); }
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot read " + path + ": " + e.getMessage());
        }
        return rows;
    }

    private void write(String path, List<String> lines) throws FileOperationException {
        Path p = Paths.get(path);
        try {
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            Files.write(p, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FileOperationException("Cannot write " + path + ": " + e.getMessage());
        }
    }

    static String[] parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { sb.append('"'); i++; }
                else if (c == '"') quoted = false;
                else sb.append(c);
            } else if (c == '"') quoted = true;
            else if (c == ',') { out.add(sb.toString().trim()); sb.setLength(0); }
            else sb.append(c);
        }
        if (quoted) throw new IllegalArgumentException("unterminated quote");
        out.add(sb.toString().trim());
        return out.toArray(new String[0]);
    }

    static String csv(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            String v = values[i] == null ? "" : values[i];
            if (v.contains(",") || v.contains("\"")) v = "\"" + v.replace("\"", "\"\"") + "\"";
            sb.append(v);
        }
        return sb.toString();
    }

    private static List<String> split(String s) {
        List<String> l = new ArrayList<>();
        if (s != null) for (String p : s.split(";")) if (!p.isBlank()) l.add(p.trim());
        return l;
    }
    private static int toInt(String s, String field) throws InvalidDataException {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { throw new InvalidDataException("'" + s + "' is not a valid number for " + field); }
    }
    private static boolean yesNo(String s) throws InvalidDataException {
        String v = s.trim().toLowerCase();
        if (v.equals("yes") || v.equals("true")) return true;
        if (v.equals("no") || v.equals("false")) return false;
        throw new InvalidDataException("'" + s + "' is not yes/no");
    }
}
