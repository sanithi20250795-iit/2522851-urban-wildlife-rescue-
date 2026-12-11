
package wildliferescue.ui;

import java.io.PrintStream;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import wildliferescue.exception.DataFileException;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.NotFoundException;
import wildliferescue.exception.ValidationException;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.io.FileManager;
import wildliferescue.enums.Action;
import wildliferescue.model.Actor;
import wildliferescue.model.AnimalFactory;
import wildliferescue.enums.AnimalType;
import wildliferescue.enums.Condition;
import wildliferescue.model.Equipment;
import wildliferescue.enums.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.StaffMember;
import wildliferescue.model.RescueCoordinator;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.Staff;
import wildliferescue.enums.TeamStatus;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.CoordinatorRegistry;
import wildliferescue.service.StaffRegistry;
import wildliferescue.util.TextTable;
import wildliferescue.service.ReportGenerator;
import wildliferescue.service.TeamMatch;
import wildliferescue.util.AppLogger;
import wildliferescue.validation.CoordinatorValidator;
import wildliferescue.validation.IncidentValidator;
import wildliferescue.validation.ReportRequest;
import wildliferescue.validation.TeamValidator;

public class ConsoleUI {
    private static final Logger LOG = AppLogger.get(ConsoleUI.class);
    private static final int MAX_LOGIN_ATTEMPTS = 3;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Validates user input before accepting it.
    private interface Check {
        String apply(String input) throws WildlifeRescueException;
    }

    private final Scanner in;
    private final PrintStream out;
    private final IncidentManager manager;
    private final CoordinatorRegistry coordinators;
    private final StaffRegistry staff;
    private final FileManager files;
    private final Path teamsFile;
    private final Path incidentsFile;
    private final Path coordinatorsFile;
    private final Path reportFile;
    private final ReportGenerator reportGenerator = new ReportGenerator();
    private Actor actor;

    public ConsoleUI(Scanner in, PrintStream out, IncidentManager manager, CoordinatorRegistry coordinators, StaffRegistry staff,
                     FileManager files, Path teamsFile, Path incidentsFile, Path coordinatorsFile, Path reportFile) {
        this.in = in;
        this.out = out;
        this.manager = manager;
        this.coordinators = coordinators;
        this.staff = staff;
        this.files = files;
        this.teamsFile = teamsFile;
        this.incidentsFile = incidentsFile;
        this.coordinatorsFile = coordinatorsFile;
        this.reportFile = reportFile;
    }

    private boolean isCoordinator() {
        return actor instanceof RescueCoordinator;
    }

    // Starts the application and displays the main menu.
    public void run() {
        out.println("..............................................");
        out.println("  Urban Wildlife Rescue Coordination System");
        out.println("..............................................");

        try {
            while (true) {
                actor = chooseActor();
                if (actor == null) break;
                menuLoop();
            }
        } catch (NoSuchElementException e) {
            out.println("\n(Input has been closed.)");
        }

        out.println("Thank you for using the system. Goodbye!");
    }

    // Login and user selection
    private Actor chooseActor() {
        while (true) {
            out.println("\nContinue as:\n  1. Reporter (member of the public)\n  2. Rescue Coordinator\n  3. Rescue Team\n  4. Staff Member\n  0. Exit");

            int choice = askInt("Select an option: ", 0, 4);

            switch (choice) {
                case 0:
                    return null;

                case 1:
                    return new Reporter();

                case 2: {
                    RescueCoordinator c = coordinatorLogin();
                    if (c != null) return c;
                    break;
                }

                case 4: {
                    StaffMember s = staffLogin();
                    if (s != null) return s;
                    break;
                }

                default: {
                    if (manager.getTeams().isEmpty()) {
                        out.println(" No rescue teams have been registered yet.");
                        break;
                    }

                    printTeamTable(manager.getTeams());

                    try {
                        return manager.getTeam(askNonEmpty("Enter your team ID: "));
                    } catch (NotFoundException e) {
                        out.println("  ! " + e.getMessage());
                    }
                }
            }
        }
    }

    // Handles coordinator login or registration.
    private RescueCoordinator coordinatorLogin() {
        if (askYesNo("Are you already registered as a Rescue Coordinator? (yes/no): ")) {
            return loginExisting();
        }

        return registerNewCoordinator();
    }

    private RescueCoordinator loginExisting() {
        String id = askValid("Coordinator ID (format RCXXX, e.g. RC001): ", CoordinatorValidator::validateId);
        RescueCoordinator existing = coordinators.find(id);

        if (existing != null && !existing.hasPassword()) return createFirstPassword(existing);

        for (int attempt = 1; attempt <= MAX_LOGIN_ATTEMPTS; attempt++) {
            String password = readSecret("Password: ");
            RescueCoordinator ok = coordinators.authenticate(id, password);

            if (ok != null) {
                out.println("  Welcome back, " + ok.getName() + "!");
                return ok;
            }

            // Uses the same message for an incorrect ID or password.
            out.println("  The ID or password is incorrect." + (attempt < MAX_LOGIN_ATTEMPTS
                    ? " Attempts remaining: " + (MAX_LOGIN_ATTEMPTS - attempt) + "." : ""));
        }

        LOG.warning("Failed coordinator login for ID " + id + " (" + MAX_LOGIN_ATTEMPTS + " attempts)");
        out.println("  Login attempts exceeded. Returning to the main menu.");
        return null;
    }

    // Allows an older account to create its first password.
    private RescueCoordinator createFirstPassword(RescueCoordinator existing) {
        out.println("  This account does not have a password yet. Confirm your name to set one.");

        String name = askValid("Your name (letters and spaces): ", IncidentValidator::validateName);

        if (!existing.getName().equalsIgnoreCase(name)) {
            out.println(" The entered details do not match.");
            LOG.warning("Failed first-password setup for " + existing.getId());
            return null;
        }

        try {
            RescueCoordinator updated = coordinators.setPassword(existing.getId(), askNewPassword());
            coordinators.save(files, coordinatorsFile);
            out.println("  Password created successfully. Welcome, " + updated.getName() + "!");
            return updated;
        } catch (WildlifeRescueException e) {
            out.println("  ! " + e.getMessage());
            return null;
        }
    }

    // Requests and confirms a new password.
    private String askNewPassword() {
        while (true) {
            String password = readSecret("Create a password (6-64 characters, at least one letter and one digit): ");

            try {
                CoordinatorValidator.validatePassword(password);
            } catch (ValidationException e) {
                out.println("  ! " + e.getMessage());
                continue;
            }

            if (password.equals(readSecret("Confirm your password: "))) return password;

            out.println(" Passwords do not match. Please try again.");
        }
    }

    // Reads passwords without displaying them when a console is available.
    private String readSecret(String prompt) {
        java.io.Console console = System.console();

        if (console != null) {
            char[] chars = console.readPassword(prompt);
            return chars == null ? "" : new String(chars);
        }

        out.print(prompt);
        return in.nextLine();
    }

    // Handles staff login or registration.
    private StaffMember staffLogin() {
        if (askYesNo("Are you already registered as a staff member? (yes/no): ")) {
            String id = askValid("Staff ID (format STXXX, e.g. ST001): ", StaffRegistry::validateId);
            StaffMember found = staff.find(id);

            if (found == null) {
                out.println("  Staff ID " + id + " was not found. Choose 'no' at the registration question to register.");
                LOG.warning("Failed staff login for ID " + id);
                return null;
            }

            out.println("  Welcome back, " + found.getName() + "!");
            return found;
        }

        out.println("\n..... New Staff Registration ......");

        String name = askValid("Your name (letters and spaces): ", IncidentValidator::validateName);
        String email = askValid("Email address (must contain @): ", IncidentValidator::validateEmail);
        String phone = askValid("Contact number (10 digits): ", IncidentValidator::validatePhone);

        StaffMember created;

        try {
            created = staff.registerNew(name, email, phone);
            staff.save();
        } catch (WildlifeRescueException e) {
            out.println("  ! " + e.getMessage());
            return null;
        }

        LOG.info("Registered new staff member " + created.getId());

        out.println("\n  Staff registration completed successfully!");
        out.println("    Staff ID : " + created.getId());
        out.println("    Name     : " + created.getName());
        out.println("    Email    : " + created.getEmail());
        out.println("    Phone    : " + created.getPhone());
        out.println("  Keep your Staff ID safe. You will need it for your next login.");

        return created;
    }

    private RescueCoordinator registerNewCoordinator() {
        out.println("\n..... New Coordinator Registration .....");

        String name = askValid("Your name (letters and spaces): ", IncidentValidator::validateName);
        String email = askValid("Email address (must contain @): ", IncidentValidator::validateEmail);
        String phone = askValid("Contact number (10 digits): ", IncidentValidator::validatePhone);
        String password = askNewPassword();

        RescueCoordinator created;

        try {
            created = coordinators.registerNew(name, email, phone, password);
        } catch (WildlifeRescueException e) {
            out.println("  ! " + e.getMessage());
            return null;
        }

        try {
            coordinators.save(files, coordinatorsFile);
        } catch (DataFileException e) {
            out.println("  ! WARNING: Could not save registration to file: " + e.getMessage());
            LOG.severe("Coordinator save failed: " + e.getMessage());
        }

        LOG.info("Registered new coordinator " + created.getId());

        out.println("\n  Coordinator registration completed successfully!");
        out.println("    Coordinator ID : " + created.getId());
        out.println("    Name           : " + created.getName());
        out.println("    Email          : " + created.getEmail());
        out.println("    Phone          : " + created.getPhone());
        out.println("  Keep your coordinator ID safe. You will need it and your password to log in.");

        return created;
    }

    // Displays available actions for the logged-in user.
    private void menuLoop() {
        while (true) {
            List<Action> actions = new ArrayList<>(actor.allowedActions());

            out.println("\n.... " + actor.getRole() + ": " + actor.getName()
                    + (actor instanceof Staff ? " (" + ((Staff) actor).getId() + ")" : "") + " .....");

            for (int i = 0; i < actions.size(); i++) {
                out.printf("  %d. %s%n", i + 1, label(actions.get(i)));
            }

            out.println("  0. Switch user / exit");

            int choice = askInt("Select an option: ", 0, actions.size());

            if (choice == 0) return;

            try {
                perform(actions.get(choice - 1));
            } catch (WildlifeRescueException e) {
                out.println("  ! " + e.getMessage());
                LOG.warning(actor.getRole() + " action failed: " + e.getMessage());
            }
        }
    }

    private String label(Action action) {
        if (actor instanceof Reporter && action == Action.VIEW_INCIDENT) return "View my reported incidents";
        return action.getLabel();
    }

    private void perform(Action action) throws WildlifeRescueException {
        switch (action) {
            case REPORT_INCIDENT:        reportIncident(); break;
            case VIEW_INCIDENT:          if (actor instanceof Reporter) viewOwnIncidents(); else viewIncidents(); break;
            case ASSIGN_TEAM:            assignTeam(); break;
            case UPDATE_STATUS:          updateStatus(); break;
            case REGISTER_TEAM:          registerTeam(); break;
            case GENERATE_REPORT:        generateReport(); break;
            case CONCURRENT_PROCESSING:  runDemo(); break;
            default: break;
        }
    }

    // Incident reporting and management
    private Reporter askReporterDetails(String who) {
        String name = askValid(who + " name (letters and spaces): ", IncidentValidator::validateName);
        String phone = askValid(who + " phone number (10 digits): ", IncidentValidator::validatePhone);
        String email = askValid(who + " email address (must contain @): ", IncidentValidator::validateEmail);

        return new Reporter(name, phone, email);
    }

    // Uses saved profile details for logged-in coordinators and staff.
    private Reporter reporterForReport() {
        if (actor instanceof Reporter) return askReporterDetails("Your");

        if (actor instanceof RescueCoordinator || actor instanceof StaffMember) {
            out.println("  Reporting as " + actor.getRole() + " " + actor.getName() + " (" + ((Staff) actor).getId() + ").");

            if (actor instanceof RescueCoordinator) {
                RescueCoordinator c = (RescueCoordinator) actor;
                return new Reporter(c.getName(), c.getPhone(), c.getEmail());
            }

            StaffMember s = (StaffMember) actor;
            return new Reporter(s.getName(), s.getPhone(), s.getEmail());
        }

        return askReporterDetails("Reporter's");
    }

    private void reportIncident() throws WildlifeRescueException {
        out.println("\n--- Report an Incident ---");

        Reporter reporter = reporterForReport();

        String type = askValid("Animal type (" + AnimalType.validNames().replace(", ", "/") + "): ",
                IncidentValidator::validateAnimalType);

        String condition = askValid("Condition (injured/trapped/displaced/abandoned): ",
                s -> Condition.fromString(s).name());

        String location = askValid("Approximate location: ", IncidentValidator::requireLocation);

        int count = askInt("Number of animals (1-" + AnimalFactory.MAX_ANIMALS + "): ", 1, AnimalFactory.MAX_ANIMALS);

        boolean danger = askYesNo("Is there immediate danger to the animal(s) or nearby people (e.g. busy road, fire, aggressive animal)? (yes/no): ");

        String special = askValid("Special requirements, separated by commas (e.g. ladder, animal carrier), or press Enter for none: ",
                s -> {
                    TeamValidator.parseEquipment(s, ErrorType.INVALID_REPORT);
                    return s.trim();
                });

        RescueIncident incident = manager.reportIncident(new ReportRequest(type, condition, location,
                String.valueOf(count), danger ? "yes" : "no", special,
                reporter.getName(), reporter.getPhone(), reporter.getEmail()));

        out.println("\n  Incident submitted successfully. ID: " + incident.getIncidentId());
        out.println("  Priority level: " + priorityText(incident));
        out.println("  Current status: " + incident.getStatus());

        if (isCoordinator()) showSuggestions(incident);

        persist();
    }

    // Allows reporters to find incidents they previously submitted.
    private void viewOwnIncidents() throws WildlifeRescueException {
        out.println("\n--- My Reported Incidents ---");
        out.println("  1. Search by incident ID\n  2. Search using my details (name, phone, email)\n  0. Back");

        int choice = askInt("Select an option: ", 0, 2);

        if (choice == 1) {
            printDetails(manager.getIncident(askNonEmpty("Incident ID: ")));
        } else if (choice == 2) {
            Reporter r = askReporterDetails("Your");
            List<RescueIncident> mine = manager.getIncidentsByReporter(r.getName(), r.getPhone(), r.getEmail());

            if (mine.isEmpty()) {
                out.println("  No incidents were found for these details.");
                return;
            }

            out.println("  Incidents submitted by " + r.getName() + ":");
            listIncidents(mine);
        }
    }

    private void viewIncidents() throws WildlifeRescueException {
        out.println("\n  1. View all incidents (most urgent first)\n  2. View pending incidents\n  3. Search incident details by ID\n  0. Back");

        int choice = askInt("Select an option: ", 0, 3);

        if (choice == 1) listIncidents(manager.getAllIncidents());
        else if (choice == 2) listIncidents(manager.getPendingIncidents());
        else if (choice == 3) printDetails(manager.getIncident(askNonEmpty("Incident ID: ")));
    }

    private void listIncidents(List<RescueIncident> list) {
        if (list.isEmpty()) {
            out.println("  (There are no incidents to display.)");
            return;
        }

        boolean score = isCoordinator();

        if (score) {
            out.printf("  %-9s %-8s %-3s %-19s %-14s %s%n",
                    "ID", "PRIORITY", "SCR", "STATUS", "ANIMALS", "LOCATION");
        } else {
            out.printf("  %-9s %-8s %-19s %-14s %s%n",
                    "ID", "PRIORITY", "STATUS", "ANIMALS", "LOCATION");
        }

        for (RescueIncident i : list) out.println("  " + i.toSummary(score));
    }

    private String priorityText(RescueIncident i) {
        return isCoordinator() ? i.getPriority() + " (score " + i.getPriorityScore() + ")" : String.valueOf(i.getPriority());
    }

    private void printDetails(RescueIncident i) {
        out.println("\n  Incident ID: " + i.getIncidentId());
        out.println("    Animals         : " + i.getAnimal() + " (" + i.getCondition() + ")");
        out.println("    Location        : " + i.getLocation());
        out.println("    Immediate danger: " + (i.isImmediateDanger() ? "Yes" : "No"));
        out.println("    Requirements    : " + (i.getRequiredEquipment().isEmpty() ? "None" : Equipment.join(i.getRequiredEquipment(), ", ")));

        if (!(actor instanceof Reporter)) out.println("    Reporter        : " + i.getReporter());

        out.println("    Reported at     : " + i.getReportedAt().format(TIME));
        out.println("    Priority        : " + priorityText(i));
        out.println("    Status          : " + i.getStatus() + (i.getAssignedTeamId() == null ? "" : ", team " + i.getAssignedTeamId()));
    }

    // Registers a new rescue team.
    private void registerTeam() throws WildlifeRescueException {
        out.println("\n..... Register a Rescue Team ......");

        String id = askValid("Team ID (letters, digits, - or _, e.g. T005): ", s -> {
            String valid = TeamValidator.validateId(s);

            if (manager.hasTeam(valid)) {
                throw new ValidationException(ErrorType.INVALID_TEAM, "Team ID " + valid + " already exists. Please enter another ID.");
            }

            return valid;
        });

        String name = askValid("Team name (letters and spaces): ", TeamValidator::validateName);

        List<String> members = new ArrayList<>();

        askValid("Members (comma separated, letters and spaces): ", s -> {
            members.clear();

            for (String m : splitCsv(s)) members.add(TeamValidator.validateMember(m));

            if (members.isEmpty()) {
                throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter at least one team member.");
            }

            return s;
        });

        Set<AnimalType> categories = EnumSet.noneOf(AnimalType.class);

        askValid("Animal categories (comma separated: " + AnimalType.validNames() + "): ", s -> {
            categories.clear();

            for (String part : splitCsv(s)) categories.add(AnimalType.fromString(part));

            if (categories.isEmpty()) {
                throw new ValidationException(ErrorType.INVALID_TEAM, "Please select at least one animal category.");
            }

            return s;
        });

        Set<String> skills = new TreeSet<>();

        askValid("Rescue skills (letters only, e.g. bird-handling, first-aid): ", s -> {
            skills.clear();

            for (String part : splitCsv(s)) skills.add(TeamValidator.validateSkill(part));

            if (skills.isEmpty()) {
                throw new ValidationException(ErrorType.INVALID_TEAM, "Please enter at least one rescue skill.");
            }

            return s;
        });

        Set<Equipment> equipment = new TreeSet<>();

        askValid("Equipment, comma separated (e.g. ladder, animal carrier) or press Enter for none: ", s -> {
            equipment.clear();
            equipment.addAll(TeamValidator.parseEquipment(s, ErrorType.INVALID_TEAM));
            return s;
        });

        TeamStatus status = TeamStatus.valueOf(askValid("Status (available/unavailable): ",
                s -> TeamStatus.fromString(s).name()));

        int max = askInt("Maximum simultaneous incidents (1-" + TeamValidator.MAX_WORKLOAD + "): ",
                1, TeamValidator.MAX_WORKLOAD);

        manager.registerTeam(new RescueTeam(id, name, members, categories, skills, equipment, status, max));

        out.println("  Rescue team " + id + " has been registered successfully.");
        persist();
    }

    // Assigns an available rescue team to an incident.
    private void assignTeam() throws WildlifeRescueException {
        out.println("\n...... Assign a Rescue Team .....");

        List<RescueIncident> pending = manager.getPendingIncidents();

        if (pending.isEmpty()) {
            out.println("  There are no incidents waiting for team assignment.");
            return;
        }

        listIncidents(pending);

        RescueIncident incident = manager.getIncident(askNonEmpty("Incident ID to assign: "));
        List<TeamMatch> matches = showSuggestions(incident);

        if (matches.isEmpty()) {
            out.println("  This incident remains in Pending Assignment.");
            persist();
            return;
        }

        String teamId = askNonEmpty("Team ID to assign: ");

        manager.assignTeam(incident.getIncidentId(), teamId);

        out.println("  Team " + teamId + " has been assigned to incident " + incident.getIncidentId() + ".");
        persist();
    }

    // Displays teams that match the incident requirements.
    private List<TeamMatch> showSuggestions(RescueIncident incident) {
        List<TeamMatch> matches = manager.findSuitableTeams(incident);

        if (matches.isEmpty()) {
            manager.markPendingAssignment(incident);
            out.println("  No suitable team is currently available. Status: " + incident.getStatus());
        } else {
            out.println("  Suitable teams for " + incident.getIncidentId() + " (best match first):");

            List<String> headers = Arrays.asList("RANK", "TEAM ID", "TEAM NAME", "LOAD (now/max)", "MATCH SCORE", "EQUIPMENT");
            List<List<String>> rows = new ArrayList<>();

            int rank = 1;

            for (TeamMatch m : matches) {
                RescueTeam t = m.getTeam();

                rows.add(Arrays.asList(String.valueOf(rank++), t.getId(), t.getName(),
                        t.getCurrentLoad() + "/" + t.getMaxSimultaneousIncidents(),
                        String.valueOf(m.getScore()),
                        t.getEquipment().isEmpty() ? "-" : Equipment.join(t.getEquipment(), "\n")));
            }

            for (String line : TextTable.render(headers, rows).split("\n")) {
                out.println("  " + line);
            }
        }

        return matches;
    }

    // Updates the status of an incident.
    private void updateStatus() throws WildlifeRescueException {
        out.println("\n.... Update Incident Status .....");

        List<RescueIncident> open = new ArrayList<>();

        for (RescueIncident i : manager.getAllIncidents()) {
            boolean mine = !(actor instanceof RescueTeam)
                    || ((RescueTeam) actor).getId().equalsIgnoreCase(i.getAssignedTeamId());

            if (i.getStatus() != IncidentStatus.COMPLETED && mine) open.add(i);
        }

        if (open.isEmpty()) {
            out.println("  There are no incidents available for updating.");
            return;
        }

        listIncidents(open);

        RescueIncident incident = manager.getIncident(askNonEmpty("Incident ID: "));

        if (actor instanceof RescueTeam && !((RescueTeam) actor).getId().equalsIgnoreCase(incident.getAssignedTeamId())) {
            out.println(" Rescue teams can only update incidents assigned to them.");
            return;
        }

        Set<IncidentStatus> options = EnumSet.noneOf(IncidentStatus.class);
        options.addAll(incident.getStatus().nextStatuses());
        options.remove(IncidentStatus.ASSIGNED);

        if (options.isEmpty()) {
            out.println("  There are no further status changes available. A coordinator must assign teams to "
                    + incident.getStatus() + " incidents.");
            return;
        }

        List<IncidentStatus> choices = new ArrayList<>(options);

        out.println("  Incident " + incident.getIncidentId() + " currently has status "
                + incident.getStatus() + ". Select the new status:");

        for (int n = 0; n < choices.size(); n++) {
            out.println("    " + (n + 1) + ". " + choices.get(n));
        }

        out.println("    0. Cancel");

        int pick = askInt("Select an option: ", 0, choices.size());

        if (pick == 0) return;

        IncidentStatus next = choices.get(pick - 1);

        manager.updateStatus(incident.getIncidentId(), next);

        out.println("  Incident " + incident.getIncidentId() + " status updated to " + next + ".");
        persist();
    }

    // Generates and saves the incident report.
    private void generateReport() throws DataFileException {
        String text = reportGenerator.generate(manager.getAllIncidents());

        out.println();
        out.println(text);

        files.writeReport(text, reportFile);
    }

    private void runDemo() {
        out.println("\nThis demonstration submits " + ConcurrencyDemo.sampleSize()
                + " sample reports (2 are deliberately invalid).");
        out.println("The reports are processed using 4 threads, followed by priority updates and team searches.");
        out.println("Valid sample incidents WILL be added to your data.");

        if (!askYesNo("Would you like to run the demonstration? (yes/no): ")) return;

        ConcurrencyDemo.run(manager, out);
        persist();
    }

    // Saves changes to the application data files.
    private void persist() {
        try {
            manager.saveData(files, teamsFile, incidentsFile);
        } catch (DataFileException e) {
            out.println(" WARNING: Unable to save the data: " + e.getMessage());
            LOG.severe("Save failed: " + e.getMessage());
        }
    }

    // Input helper methods
    private String askNonEmpty(String prompt) {
        while (true) {
            out.print(prompt);

            String s = in.nextLine().trim();

            if (!s.isEmpty()) return s;

            out.println(" Please fill in this field.");
        }
    }

    private String askValid(String prompt, Check check) {
        while (true) {
            out.print(prompt);

            try {
                return check.apply(in.nextLine());
            } catch (WildlifeRescueException e) {
                out.println("  ! " + e.getMessage());
            }
        }
    }

    private int askInt(String prompt, int min, int max) {
        while (true) {
            out.print(prompt);

            try {
                int n = Integer.parseInt(in.nextLine().trim());

                if (n >= min && n <= max) return n;

            } catch (NumberFormatException ignored) {
                // Displays the validation message below.
            }

            out.println(" Enter a whole number between " + min + " and " + max + ", please.");
        }
    }

    // Displays rescue teams in a formatted table.
    private void printTeamTable(java.util.Collection<RescueTeam> teams) {
        out.println("  Registered Rescue Teams:");

        List<String> headers = Arrays.asList("TEAM ID", "TEAM NAME", "STATUS", "LOAD (now/max)", "ANIMALS", "SKILLS", "EQUIPMENT");
        List<List<String>> rows = new ArrayList<>();

        for (RescueTeam t : teams) {
            rows.add(Arrays.asList(t.getId(), t.getName(), t.getStatus().toString(),
                    t.getCurrentLoad() + "/" + t.getMaxSimultaneousIncidents(),
                    joinLower(t.getAnimalCategories()), String.join("\n", t.getSkills()),
                    t.getEquipment().isEmpty() ? "-" : Equipment.join(t.getEquipment(), "\n")));
        }

        for (String line : TextTable.render(headers, rows).split("\n")) {
            out.println("  " + line);
        }
    }

    private static String joinLower(java.util.Collection<?> items) {
        StringBuilder sb = new StringBuilder();

        for (Object o : items) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(o.toString().toLowerCase(java.util.Locale.ROOT));
        }

        return sb.length() == 0 ? "-" : sb.toString();
    }

    private boolean askYesNo(String prompt) {
        while (true) {
            out.print(prompt);

            try {
                return IncidentValidator.parseDanger(in.nextLine());
            } catch (ValidationException e) {
                out.println(" Please enter either yes or no.");
            }
        }
    }

    private static List<String> splitCsv(String text) {
        List<String> parts = new ArrayList<>();

        for (String s : text.split("[,;]")) {
            if (!s.trim().isEmpty()) parts.add(s.trim());
        }

        return parts;
    }
}
