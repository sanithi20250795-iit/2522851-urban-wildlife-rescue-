package wildliferescue.service;

import wildliferescue.enums.Priority;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import wildliferescue.exception.AssignmentException;
import wildliferescue.exception.DataFileException;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.NotFoundException;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.io.FileManager;
import wildliferescue.io.LoadResult;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalFactory;
import wildliferescue.enums.Condition;
import wildliferescue.model.Equipment;
import wildliferescue.enums.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.util.AppLogger;
import wildliferescue.validation.IncidentValidator;
import wildliferescue.validation.ReportRequest;
import wildliferescue.validation.TeamValidator;

public class IncidentManager {
    private static final Logger LOG = AppLogger.get(IncidentManager.class);

    private final Map<String, RescueIncident> incidents = new ConcurrentHashMap<>();
    private final Map<String, RescueTeam> teams = new ConcurrentHashMap<>();
    private static final Pattern TEAM_NUMBER = Pattern.compile("^T(\\d+)$");
    private final AtomicInteger sequence = new AtomicInteger();
    private final Object workflowLock = new Object();
    private final PriorityCalculator priorityCalculator;
    private final TeamMatcher teamMatcher;

    public IncidentManager() {
        this(new PriorityCalculator(), new TeamMatcher());
    }

    public IncidentManager(PriorityCalculator priorityCalculator, TeamMatcher teamMatcher) {
        this.priorityCalculator = priorityCalculator;
        this.teamMatcher = teamMatcher;
    }

    private static String key(String id) {
        return id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
    }

    // Registers a rescue team after validating its details.
    public void registerTeam(RescueTeam team) throws WildlifeRescueException {
        TeamValidator.validate(team);

        if (teams.putIfAbsent(key(team.getId()), team) != null) {
            throw new ValidationException(
                    ErrorType.INVALID_TEAM,
                    "Team ID " + team.getId() + " already exists."
            );
        }

        LOG.info("Team " + team.getId() + " registered successfully.");
    }

    public RescueTeam getTeam(String id) throws NotFoundException {
        RescueTeam t = teams.get(key(id));

        if (t == null) {
            throw new NotFoundException(
                    ErrorType.TEAM_NOT_FOUND,
                    "Team " + id + " was not found."
            );
        }

        return t;
    }

    public boolean hasTeam(String id) {
        return teams.containsKey(key(id));
    }

    // Generates the next available team ID.
    public synchronized String nextTeamId() {
        int highest = 0;

        for (String id : teams.keySet()) {
            Matcher m = TEAM_NUMBER.matcher(id);

            if (m.matches()) {
                try {
                    highest = Math.max(highest, Integer.parseInt(m.group(1)));
                } catch (NumberFormatException ignored) {
                    // Ignores team numbers that are too large.
                }
            }
        }

        String id;

        do {
            id = String.format("T%03d", ++highest);
        } while (teams.containsKey(key(id)));

        return id;
    }

    public List<RescueTeam> getTeams() {
        List<RescueTeam> list = new ArrayList<>(teams.values());
        list.sort((a, b) -> a.getId().compareToIgnoreCase(b.getId()));
        return list;
    }

    // Creates, assesses and stores a new incident.
    public RescueIncident reportIncident(ReportRequest request) throws WildlifeRescueException {
        IncidentValidator.validate(request);

        RescueIncident incident = build(nextIncidentId(), request);
        priorityCalculator.assess(incident);
        addIncident(incident);

        if (findSuitableTeams(incident).isEmpty()) {
            markPendingAssignment(incident);
        }

        LOG.info("Incident " + incident.getIncidentId() + " reported. Priority "
                + incident.getPriority() + ", score " + incident.getPriorityScore()
                + ", status " + incident.getStatus() + ".");

        return incident;
    }

    private RescueIncident build(String id, ReportRequest r) throws WildlifeRescueException {
        Animal animal = AnimalFactory.create(
                r.getAnimalType(),
                IncidentValidator.parseCount(r.getCount())
        );

        Condition condition = Condition.fromString(r.getCondition());

        return new RescueIncident(
                id,
                animal,
                condition,
                r.getLocation().trim(),
                IncidentValidator.parseDanger(r.getImmediateDanger()),
                Equipment.parseList(r.getSpecialRequirements()),
                new Reporter(
                        IncidentValidator.validateName(r.getReporterName()),
                        r.getReporterPhone().trim(),
                        r.getReporterEmail().trim()
                ),
                LocalDateTime.now().withNano(0)
        );
    }

    // Adds an existing incident and prevents duplicate IDs.
    public void addIncident(RescueIncident incident) throws AssignmentException {
        if (incidents.putIfAbsent(key(incident.getIncidentId()), incident) != null) {
            throw new AssignmentException(
                    ErrorType.DUPLICATE_INCIDENT,
                    "Incident ID " + incident.getIncidentId() + " already exists."
            );
        }

        Matcher m = Pattern.compile("(\\d+)$").matcher(incident.getIncidentId());

        if (m.find()) {
            try {
                sequence.accumulateAndGet(Integer.parseInt(m.group(1)), Math::max);
            } catch (NumberFormatException ignored) {
                // Ignores incident numbers that are too large.
            }
        }
    }

    private String nextIncidentId() {
        String id;

        do {
            id = String.format("INC-%04d", sequence.incrementAndGet());
        } while (incidents.containsKey(id));

        return id;
    }

    public RescueIncident getIncident(String id) throws NotFoundException {
        RescueIncident i = incidents.get(key(id));

        if (i == null) {
            throw new NotFoundException(
                    ErrorType.INCIDENT_NOT_FOUND,
                    "Incident " + id + " was not found."
            );
        }

        return i;
    }

    public List<RescueIncident> getAllIncidents() {
        List<RescueIncident> list = new ArrayList<>(incidents.values());
        Collections.sort(list);
        return list;
    }

    // Finds incidents matching the reporter's details.
    public List<RescueIncident> getIncidentsByReporter(String name, String phone, String email) {
        List<RescueIncident> list = new ArrayList<>();

        for (RescueIncident i : incidents.values()) {
            if (i.getReporter().matches(name, phone, email)) {
                list.add(i);
            }
        }

        Collections.sort(list);
        return list;
    }

    public List<RescueIncident> getPendingIncidents() {
        List<RescueIncident> list = new ArrayList<>();

        for (RescueIncident i : incidents.values()) {
            if (i.getStatus().isPending()) {
                list.add(i);
            }
        }

        Collections.sort(list);
        return list;
    }

    // Finds teams that meet the incident requirements.
    public List<TeamMatch> findSuitableTeams(RescueIncident incident) {
        return teamMatcher.findSuitableTeams(incident, teams.values());
    }

    // Marks an incident as waiting for a team.
    public void markPendingAssignment(RescueIncident incident) {
        synchronized (workflowLock) {
            if (incident.getStatus() == IncidentStatus.REPORTED) {
                incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
                LOG.info("Incident " + incident.getIncidentId() + " marked as pending assignment.");
            }
        }
    }

    // Assigns a team while preventing conflicting assignments.
    public void assignTeam(String incidentId, String teamId) throws WildlifeRescueException {
        synchronized (workflowLock) {
            RescueIncident incident = getIncident(incidentId);
            RescueTeam team = getTeam(teamId);

            if (!incident.getStatus().isPending()) {
                throw new ValidationException(
                        ErrorType.INVALID_STATUS,
                        "Incident " + incident.getIncidentId() + " is already "
                                + incident.getStatus() + " and cannot be assigned."
                );
            }

            teamMatcher.ensureAssignable(incident, team);
            team.assignIncident();
            incident.setAssignedTeamId(team.getId());
            incident.setStatus(IncidentStatus.ASSIGNED);

            LOG.info("Incident " + incident.getIncidentId()
                    + " assigned to team " + team.getId() + ".");
        }
    }

    // Updates the incident status and releases the team when completed.
    public void updateStatus(String incidentId, IncidentStatus newStatus)
            throws WildlifeRescueException {

        synchronized (workflowLock) {
            RescueIncident incident = getIncident(incidentId);
            IncidentStatus current = incident.getStatus();

            if (newStatus == IncidentStatus.ASSIGNED) {
                throw new ValidationException(
                        ErrorType.INVALID_STATUS,
                        "Use 'Assign rescue team' to assign an incident."
                );
            }

            if (!current.canMoveTo(newStatus)) {
                throw new ValidationException(
                        ErrorType.INVALID_STATUS,
                        "Cannot change status from " + current + " to " + newStatus
                                + ". Allowed statuses. " + current.nextStatuses() + "."
                );
            }

            incident.setStatus(newStatus);

            if (newStatus == IncidentStatus.COMPLETED
                    && incident.getAssignedTeamId() != null) {
                try {
                    getTeam(incident.getAssignedTeamId()).releaseIncident();
                } catch (NotFoundException e) {
                    LOG.warning("Completed incident references an unknown team. "
                            + e.getMessage());
                }
            }

            LOG.info("Incident " + incident.getIncidentId()
                    + " status changed from " + current + " to " + newStatus + ".");
        }
    }

    // Processes multiple incident reports using separate threads.
    public BatchResult processReportsConcurrently(List<ReportRequest> requests, int threads) {
        BatchResult result = new BatchResult();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));

        try {
            List<Future<RescueIncident>> futures = new ArrayList<>();
            final Map<String, String> threadNames = new ConcurrentHashMap<>();

            for (ReportRequest request : requests) {
                futures.add(pool.submit(() -> {
                    RescueIncident i = reportIncident(request);
                    threadNames.put(i.getIncidentId(), Thread.currentThread().getName());
                    return i;
                }));
            }

            for (Future<RescueIncident> f : futures) {
                try {
                    RescueIncident i = f.get();
                    result.addCreated(i, threadNames.getOrDefault(i.getIncidentId(), "?"));
                } catch (ExecutionException e) {
                    result.addError(
                            e.getCause() == null ? e.getMessage() : e.getCause().getMessage()
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    result.addError("Processing was interrupted.");
                    break;
                }
            }
        } finally {
            pool.shutdown();
        }

        return result;
    }

    // Recalculates incident priorities using multiple threads.
    public int recalculatePrioritiesConcurrently(int threads) {
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));
        int done = 0;

        try {
            List<Callable<Boolean>> tasks = new ArrayList<>();

            for (RescueIncident incident : incidents.values()) {
                tasks.add(() -> {
                    priorityCalculator.assess(incident);
                    return Boolean.TRUE;
                });
            }

            for (Future<Boolean> f : pool.invokeAll(tasks)) {
                try {
                    if (f.get()) done++;
                } catch (ExecutionException e) {
                    LOG.warning("Priority recalculation failed. " + e.getCause());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            pool.shutdown();
        }

        return done;
    }

    // Searches for suitable teams for pending incidents concurrently.
    public Map<String, List<TeamMatch>> searchTeamsForPendingConcurrently(int threads) {
        Map<String, List<TeamMatch>> results = new TreeMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));

        try {
            List<RescueIncident> pending = getPendingIncidents();
            List<Future<List<TeamMatch>>> futures = new ArrayList<>();

            for (RescueIncident incident : pending) {
                futures.add(pool.submit(() -> findSuitableTeams(incident)));
            }

            for (int i = 0; i < pending.size(); i++) {
                try {
                    results.put(pending.get(i).getIncidentId(), futures.get(i).get());
                } catch (ExecutionException e) {
                    LOG.warning("Team search failed. " + e.getCause());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            pool.shutdown();
        }

        return results;
    }

    // Loads teams and incidents from their files.
    public List<String> loadData(FileManager files, Path teamsFile, Path incidentsFile)
            throws WildlifeRescueException {

        List<String> notes = new ArrayList<>();

        try {
            LoadResult<RescueTeam> loadedTeams = files.loadTeams(teamsFile);
            notes.addAll(loadedTeams.getErrors());

            for (RescueTeam t : loadedTeams.getItems()) {
                try {
                    registerTeam(t);
                } catch (WildlifeRescueException e) {
                    notes.add("Team " + t.getId() + ": " + e.getMessage());
                }
            }
        } catch (DataFileException e) {
            notes.add(e.getMessage() + " (no teams loaded)");
        }

        if (Files.exists(incidentsFile)) {
            LoadResult<RescueIncident> loaded = files.loadIncidents(incidentsFile);
            notes.addAll(loaded.getErrors());

            for (RescueIncident i : loaded.getItems()) {
                try {
                    if (i.getPriority() == null) {
                        priorityCalculator.assess(i);
                    }

                    addIncident(i);
                } catch (WildlifeRescueException e) {
                    notes.add("Incident " + i.getIncidentId() + ": " + e.getMessage());
                }
            }
        } else {
            notes.add("Incident file not found. Starting with no incidents. File: " + incidentsFile);
        }

        synchronizeTeamWorkloads();
        return notes;
    }

    // Recalculates each team's current workload from active incidents.
    private void synchronizeTeamWorkloads() {
        for (RescueTeam team : teams.values()) {
            int load = 0;

            for (RescueIncident i : incidents.values()) {
                if (i.getStatus().isActive()
                        && team.getId().equalsIgnoreCase(i.getAssignedTeamId())) {
                    load++;
                }
            }

            team.setCurrentLoad(load);
        }
    }

    // Saves the current teams and incidents.
    public void saveData(FileManager files, Path teamsFile, Path incidentsFile)
            throws DataFileException {

        files.saveTeams(getTeams(), teamsFile);
        files.saveIncidents(sortedById(incidents.values()), incidentsFile);
    }

    private List<RescueIncident> sortedById(Collection<RescueIncident> source) {
        List<RescueIncident> list = new ArrayList<>(source);
        list.sort((a, b) -> a.getIncidentId().compareToIgnoreCase(b.getIncidentId()));
        return list;
    }
}