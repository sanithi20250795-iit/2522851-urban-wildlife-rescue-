
package wildliferescue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import wildliferescue.enums.*;
import wildliferescue.exception.*;
import wildliferescue.io.FileManager;
import wildliferescue.io.LoadResult;
import wildliferescue.model.*;
import wildliferescue.service.*;
import wildliferescue.util.TextTable;
import wildliferescue.validation.*;
import wildliferescue.validation.ReportRequest;

public class TestRunner {

    // Defines the code executed by each test
    private interface Body {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) {

        // Test incident priority calculation
        test("Priority: injured + danger + many animals on highway is CRITICAL", () -> {
            RescueIncident i = incident("T-1", new Mammal(5), Condition.INJURED, "Highway 5", true);
            new PriorityCalculator().assess(i);
            eq(Priority.CRITICAL, i.getPriority());
            eq(30 + 35 + 10 + 15 + 6, i.getPriorityScore());
        });

        test("Priority: displaced single reptile in a garden is LOW", () -> {
            RescueIncident i = incident("T-2", new Reptile(1), Condition.DISPLACED, "Garden Lane", false);
            new PriorityCalculator().assess(i);
            eq(Priority.LOW, i.getPriority());
        });

        test("Priority: category boundaries", () -> {
            eq(Priority.CRITICAL, Priority.fromScore(70));
            eq(Priority.HIGH, Priority.fromScore(69));
            eq(Priority.HIGH, Priority.fromScore(50));
            eq(Priority.MEDIUM, Priority.fromScore(30));
            eq(Priority.LOW, Priority.fromScore(29));
        });

        test("Priority: critical incidents sort before lower ones (Comparable)", () -> {
            RescueIncident low = incident("A", new Reptile(1), Condition.DISPLACED, "Garden", false);
            RescueIncident crit = incident("B", new Bird(2), Condition.INJURED, "Rooftop", true);
            PriorityCalculator pc = new PriorityCalculator();
            pc.assess(low);
            pc.assess(crit);
            List<RescueIncident> list = new ArrayList<>(Arrays.asList(low, crit));
            java.util.Collections.sort(list);
            eq("B", list.get(0).getIncidentId());
        });

        // Test exception handling
        test("Exception: invalid animal type", () -> thrown(ValidationException.class, ErrorType.INVALID_ANIMAL_TYPE,
                () -> new IncidentManager().reportIncident(req("dragon", "injured", "Road", "1", "no", "", "Sam", "0771234567"))));

        test("Exception: missing location", () -> thrown(ValidationException.class, ErrorType.MISSING_LOCATION,
                () -> new IncidentManager().reportIncident(req("bird", "injured", "  ", "1", "no", "", "Sam", "0771234567"))));

        test("Exception: invalid count / danger / contact", () -> {
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> new IncidentManager().reportIncident(req("bird", "injured", "Road", "abc", "no", "", "Sam", "0771234567")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> new IncidentManager().reportIncident(req("bird", "injured", "Road", "0", "no", "", "Sam", "0771234567")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> new IncidentManager().reportIncident(req("bird", "injured", "Road", "1", "maybe", "", "Sam", "0771234567")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> new IncidentManager().reportIncident(req("bird", "injured", "Road", "1", "no", "", "Sam", "not-a-contact")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> new IncidentManager().reportIncident(req("bird", "broken", "Road", "1", "no", "", "Sam", "0771234567")));
        });

        test("Exception: invalid priority information", () -> {
            thrown(ValidationException.class, ErrorType.INVALID_PRIORITY, () -> Priority.fromScore(-1));
            thrown(ValidationException.class, ErrorType.INVALID_PRIORITY, () -> Priority.fromScore(Priority.MAX_SCORE + 1));
            thrown(ValidationException.class, ErrorType.INVALID_PRIORITY, () -> Priority.fromString("urgent"));
        });

        test("Exception: invalid team information", () -> {
            IncidentManager m = new IncidentManager();
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> m.registerTeam(team("bad id!", TeamStatus.AVAILABLE, 1, AnimalType.BIRD)));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> m.registerTeam(team("T9", TeamStatus.AVAILABLE, 0, AnimalType.BIRD)));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> m.registerTeam(new RescueTeam("T8", "No members", new ArrayList<String>(),
                    set(AnimalType.BIRD), strings("bird-handling"), new java.util.TreeSet<Equipment>(), TeamStatus.AVAILABLE, 1)));
            m.registerTeam(team("T1", TeamStatus.AVAILABLE, 1, AnimalType.BIRD));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> m.registerTeam(team("t1", TeamStatus.AVAILABLE, 1, AnimalType.BIRD)));
        });

        test("Team registration: IDs are generated automatically; equipment is required", () -> {
            IncidentManager m = new IncidentManager();
            eq("T001", m.nextTeamId());
            m.registerTeam(team("T001", TeamStatus.AVAILABLE, 1, AnimalType.BIRD));
            eq("T002", m.nextTeamId());
            m.registerTeam(team("T007", TeamStatus.AVAILABLE, 1, AnimalType.BIRD));
            m.registerTeam(team("OWL-1", TeamStatus.AVAILABLE, 1, AnimalType.BIRD));
            eq("T008", m.nextTeamId());            // continues after the highest T number, ignores other formats
            m.registerTeam(team(m.nextTeamId(), TeamStatus.AVAILABLE, 1, AnimalType.BIRD));
            eq("T009", m.nextTeamId());
            eq(1, wildliferescue.validation.TeamValidator.parseRequiredEquipment("ladder", ErrorType.INVALID_TEAM).size());
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.parseRequiredEquipment("", ErrorType.INVALID_TEAM));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.parseRequiredEquipment("   ", ErrorType.INVALID_TEAM));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.parseRequiredEquipment("ladder; net", ErrorType.INVALID_TEAM));
        });

        test("Exception: duplicate incident IDs", () -> {
            IncidentManager m = new IncidentManager();
            m.addIncident(incident("DUP-1", new Bird(1), Condition.INJURED, "Road", false));
            thrown(AssignmentException.class, ErrorType.DUPLICATE_INCIDENT, () -> m.addIncident(incident("dup-1", new Bird(1), Condition.INJURED, "Road", false)));
        });

        test("Exception: unknown incident / team", () -> {
            IncidentManager m = new IncidentManager();
            thrown(NotFoundException.class, ErrorType.INCIDENT_NOT_FOUND, () -> m.getIncident("NOPE"));
            thrown(NotFoundException.class, ErrorType.TEAM_NOT_FOUND, () -> m.getTeam("NOPE"));
        });

        // Test team matching and assignment
        test("Matching: only compatible, skilled, equipped, available teams are suggested", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "injured", "Rooftop", "1", "yes", "ladder", "Sam", "0771234567"));
            List<TeamMatch> matches = m.findSuitableTeams(i);
            eq(1, matches.size());
            eq("T1", matches.get(0).getTeam().getId());
        });

        test("Matching: no suitable team -> Pending Assignment", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("mammal", "injured", "Park", "1", "no", "", "Sam", "0771234567"));
            eq(IncidentStatus.PENDING_ASSIGNMENT, i.getStatus());
            eq(1, m.getPendingIncidents().size());
        });

        test("Exception: assigning an unavailable team", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            thrown(AssignmentException.class, ErrorType.TEAM_UNAVAILABLE, () -> m.assignTeam(i.getIncidentId(), "T2"));
        });

        test("Exception: assigning a team without the required equipment", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "displaced", "Park", "1", "no", "helicopter", "Sam", "0771234567"));
            thrown(AssignmentException.class, ErrorType.MISSING_EQUIPMENT, () -> m.assignTeam(i.getIncidentId(), "T1"));
        });

        test("Exception: assigning an incompatible team", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("reptile", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            thrown(AssignmentException.class, ErrorType.TEAM_INCOMPATIBLE, () -> m.assignTeam(i.getIncidentId(), "T1"));
        });

        test("Workflow: assign -> in progress -> completed frees the team; illegal transitions rejected", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            m.assignTeam(i.getIncidentId(), "T1");
            eq(IncidentStatus.ASSIGNED, i.getStatus());
            eq(TeamStatus.ASSIGNED, m.getTeam("T1").getStatus()); // max workload is 1
            thrown(ValidationException.class, ErrorType.INVALID_STATUS, () -> m.assignTeam(i.getIncidentId(), "T1"));
            thrown(ValidationException.class, ErrorType.INVALID_STATUS, () -> m.updateStatus(i.getIncidentId(), IncidentStatus.REPORTED));
            m.updateStatus(i.getIncidentId(), IncidentStatus.IN_PROGRESS);
            m.updateStatus(i.getIncidentId(), IncidentStatus.COMPLETED);
            eq(TeamStatus.AVAILABLE, m.getTeam("T1").getStatus());
            eq(0, m.getTeam("T1").getCurrentLoad());
        });

        test("Workload: team at maximum workload cannot take another incident", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident a = m.reportIncident(req("bird", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            RescueIncident b = m.reportIncident(req("bird", "displaced", "Garden", "1", "no", "", "Sam", "0771234567"));
            m.assignTeam(a.getIncidentId(), "T1");
            thrown(AssignmentException.class, ErrorType.TEAM_UNAVAILABLE, () -> m.assignTeam(b.getIncidentId(), "T1"));
        });

        // Test file operations
        test("Files: save then load round-trip keeps incidents and teams", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "injured", "Rooftop, City \"Hall\"", "3", "yes", "ladder", "Sam", "0771234567"));
            m.assignTeam(i.getIncidentId(), "T1");
            FileManager fm = new FileManager();
            m.saveData(fm, dir.resolve("teams.csv"), dir.resolve("incidents.csv"));

            IncidentManager m2 = new IncidentManager();
            List<String> notes = m2.loadData(fm, dir.resolve("teams.csv"), dir.resolve("incidents.csv"));
            eq(0, notes.size());
            RescueIncident back = m2.getIncident(i.getIncidentId());
            eq("Rooftop, City \"Hall\"", back.getLocation());
            eq(IncidentStatus.ASSIGNED, back.getStatus());
            eq("T1", back.getAssignedTeamId());
            eq(i.getPriorityScore(), back.getPriorityScore());
            eq(3, back.getAnimal().getCount());
            eq(1, m2.getTeam("T1").getCurrentLoad()); // workload recalculated

            eq(3, m2.getTeams().size());

            // Check that new incident IDs continue correctly
            RescueIncident next = m2.reportIncident(req("bird", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            check(!next.getIncidentId().equals(i.getIncidentId()), "new ID must differ");
        });

        test("Files: invalid CSV rows are skipped and reported", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Path f = dir.resolve("incidents.csv");
            Files.write(f, Arrays.asList(String.join(",", "incidentId", "animalType", "condition", "location", "animalCount",
                            "immediateDanger", "specialRequirements", "reporterName", "reporterPhone", "reporterEmail", "reportedAt",
                            "priorityScore", "priority", "status", "assignedTeamId"),
                    "OK-1,BIRD,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,REPORTED,",
                    "BAD-1,DRAGON,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,REPORTED,",
                    "BAD-2,BIRD,INJURED,,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,REPORTED,",
                    "BAD-3,BIRD,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,10,CRITICAL,REPORTED,",
                    "BAD-4,BIRD,INJURED,Road,xx,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,REPORTED,",
                    "BAD-5,BIRD,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,yesterday,,,REPORTED,",
                    "BAD-6,BIRD,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,ASSIGNED,",
                    "OK-1,BIRD,INJURED,Road,1,yes,,Sam,0771234567,sam@example.com,2026-11-28T09:15:00,,,REPORTED,",
                    "BAD-7,BIRD,INJURED,\"Unclosed,1"));
            LoadResult<RescueIncident> r = new FileManager().loadIncidents(f);
            eq(1, r.getItems().size());
            eq(8, r.getErrors().size());
        });

        test("Files: bad header, empty file and missing file", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Files.write(dir.resolve("bad.csv"), Arrays.asList("a,b,c", "1,2,3"));
            Files.write(dir.resolve("empty.csv"), new ArrayList<String>());
            thrown(DataFileException.class, ErrorType.INVALID_CSV, () -> new FileManager().loadTeams(dir.resolve("bad.csv")));
            thrown(DataFileException.class, ErrorType.INVALID_CSV, () -> new FileManager().loadIncidents(dir.resolve("empty.csv")));
            thrown(DataFileException.class, ErrorType.FILE_ERROR, () -> new FileManager().loadTeams(dir.resolve("missing.csv")));
        });

        test("Files: write failure is reported as DataFileException", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Path blocker = dir.resolve("blocker");
            Files.write(blocker, Arrays.asList("i am a file, not a folder"));
            thrown(DataFileException.class, ErrorType.FILE_ERROR, () -> new FileManager().saveIncidents(new ArrayList<RescueIncident>(), blocker.resolve("x.csv")));
        });

        test("Report: lists completed and pending incidents", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident a = m.reportIncident(req("bird", "displaced", "Park", "1", "no", "", "Sam", "0771234567"));
            m.reportIncident(req("mammal", "injured", "Park", "1", "no", "", "Sam", "0771234567"));
            m.assignTeam(a.getIncidentId(), "T1");
            m.updateStatus(a.getIncidentId(), IncidentStatus.COMPLETED);
            String text = new ReportGenerator().generate(m.getAllIncidents());
            check(text.contains("COMPLETED INCIDENTS") && text.contains("PENDING INCIDENTS"), "sections");
            check(text.contains("Completed       : 1") && text.contains("Pending         : 1"), "summary counts");
        });

        // Test concurrent operations
        test("Concurrency: 200 reports on 8 threads get 200 unique IDs", () -> {
            IncidentManager m = managerWithTeams();
            List<ReportRequest> reqs = new ArrayList<>();
            for (int n = 0; n < 200; n++) {
                reqs.add(req(n % 2 == 0 ? "bird" : "mammal", "injured", "Road " + n, "2", "yes", "", "Sam", "0771234567"));
            }
            BatchResult r = m.processReportsConcurrently(reqs, 8);
            eq(200, r.getCreated().size());
            eq(0, r.getErrors().size());
            Set<String> ids = new HashSet<>();
            for (RescueIncident i : r.getCreated()) ids.add(i.getIncidentId());
            eq(200, ids.size());
            eq(200, m.getAllIncidents().size());
        });

        test("Concurrency: invalid reports are rejected individually, valid ones still processed", () -> {
            IncidentManager m = managerWithTeams();
            List<ReportRequest> reqs = Arrays.asList(
                    req("bird", "injured", "Road", "1", "no", "", "Sam", "0771234567"),
                    req("dragon", "injured", "Road", "1", "no", "", "Sam", "0771234567"),
                    req("bird", "injured", "", "1", "no", "", "Sam", "0771234567"));
            BatchResult r = m.processReportsConcurrently(reqs, 3);
            eq(1, r.getCreated().size());
            eq(2, r.getErrors().size());
        });

        test("Concurrency: parallel priority recalculation and team search", () -> {
            IncidentManager m = managerWithTeams();
            for (int n = 0; n < 30; n++) {
                m.reportIncident(req("mammal", "injured", "Park " + n, "1", "no", "", "Sam", "0771234567"));
            }
            eq(30, m.recalculatePrioritiesConcurrently(4));
            Map<String, List<TeamMatch>> res = m.searchTeamsForPendingConcurrently(4);
            eq(30, res.size());
        });

        test("Concurrency: 20 threads race to assign 20 incidents to a team with capacity 1 -> exactly one wins", () -> {
            IncidentManager m = managerWithTeams();
            List<String> ids = new ArrayList<>();
            for (int n = 0; n < 20; n++) {
                ids.add(m.reportIncident(req("bird", "displaced", "Park " + n, "1", "no", "", "Sam", "0771234567")).getIncidentId());
            }

            ExecutorService pool = Executors.newFixedThreadPool(20);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger ok = new AtomicInteger();

            for (String id : ids) {
                pool.submit(() -> {
                    try {
                        start.await();
                        m.assignTeam(id, "T1");
                        ok.incrementAndGet();
                    } catch (WildlifeRescueException | InterruptedException ignored) {
                        // Expected when another thread gets the team first
                    }
                });
            }

            start.countDown();
            pool.shutdown();
            check(pool.awaitTermination(10, TimeUnit.SECONDS), "pool finished");
            eq(1, ok.get());
            eq(1, m.getTeam("T1").getCurrentLoad());
        });

        // Test input validation rules
        test("Validation: names are letters and spaces only", () -> {
            eq("Anna Silva", wildliferescue.validation.IncidentValidator.validateName("  Anna   Silva "));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validateName("Anna5"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validateName("A. Silva"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validateName(" "));
        });

        test("Validation: phone is exactly 10 digits, email must contain @", () -> {
            eq("0771234567", wildliferescue.validation.IncidentValidator.validatePhone("0771234567"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validatePhone("077123456"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validatePhone("07712345678"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validatePhone("077-123-4567"));
            eq("a@b.com", wildliferescue.validation.IncidentValidator.validateEmail("a@b.com"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validateEmail("ab.com"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> wildliferescue.validation.IncidentValidator.validateEmail("@b.com"));
        });

        test("Validation: team ID, name, member and skill rules", () -> {
            eq("T001", wildliferescue.validation.TeamValidator.validateId("T001"));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.validateId("T 1!"));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.validateName("Team 7"));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.validateMember("John2"));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> wildliferescue.validation.TeamValidator.validateSkill("first-aid2"));
            eq("bird-handling", wildliferescue.validation.TeamValidator.validateSkill("Bird Handling"));
        });

        test("Access: rescue team cannot assign; coordinator can; reporter can report and view", () -> {
            check(!new RescueTeam("T1", "X", Arrays.asList("A"), set(AnimalType.BIRD), strings("s"), equip(), TeamStatus.AVAILABLE, 1)
                    .canPerform(Action.ASSIGN_TEAM), "team must not assign");
            check(new RescueCoordinator("RC001", "Sam Lee", "sam@example.com", "0771234567").canPerform(Action.ASSIGN_TEAM), "coordinator assigns");
            check(new Reporter().canPerform(Action.VIEW_INCIDENT) && new Reporter().canPerform(Action.REPORT_INCIDENT), "reporter");
            check(!new Reporter().canPerform(Action.ASSIGN_TEAM), "reporter must not assign");
        });

        test("Reporter sees only incidents they reported", () -> {
            IncidentManager m = managerWithTeams();
            m.reportIncident(new ReportRequest("bird", "injured", "Park", "1", "no", "", "Anna Silva", "0771111111", "anna@example.com"));
            m.reportIncident(new ReportRequest("bird", "injured", "Road", "1", "no", "", "Ben Fernando", "0772222222", "ben@example.com"));
            eq(1, m.getIncidentsByReporter("anna silva", "0771111111", "ANNA@example.com").size());
            eq(0, m.getIncidentsByReporter("Anna Silva", "0772222222", "anna@example.com").size());
            eq(2, m.getAllIncidents().size());
        });

        test("Scores: summary hides the score unless requested; team match text has no score", () -> {
            RescueIncident i = incident("S-1", new Bird(1), Condition.INJURED, "Road", true);
            new PriorityCalculator().assess(i);
            check(!i.toSummary(false).contains(String.valueOf(i.getPriorityScore()) + " "), "score hidden");
            check(i.toSummary(true).contains(String.valueOf(i.getPriorityScore())), "score shown");
            check(!new TeamMatch(managerWithTeams().getTeam("T1"), 90).toString().contains("match score"), "no match score");
        });

        // Test coordinator management
        test("Coordinator: ID must be RC followed by 3 digits (normalised to upper case)", () -> {
            eq("RC001", wildliferescue.validation.CoordinatorValidator.validateId(" rc001 "));
            for (String bad : new String[]{"RC01", "RC0001", "R001", "RCABC", "", "XC001"}) {
                thrown(ValidationException.class, ErrorType.INVALID_COORDINATOR, () -> wildliferescue.validation.CoordinatorValidator.validateId(bad));
            }
        });

        test("Coordinator: register, duplicate rejected, invalid profile rejected, CSV round-trip", () -> {
            CoordinatorRegistry reg = new CoordinatorRegistry();
            reg.register(new RescueCoordinator("RC001", "Kamal Perera", "k@example.com", "0771234567"));
            thrown(ValidationException.class, ErrorType.INVALID_COORDINATOR, () -> reg.register(new RescueCoordinator("rc001", "Other Person", "o@example.com", "0771234567")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> reg.register(new RescueCoordinator("RC002", "Bad Phone", "b@example.com", "123")));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> reg.register(new RescueCoordinator("RC003", "Bad3 Name", "b@example.com", "0771234567")));
            check(reg.find("RC001") != null && reg.find("RC999") == null, "find");
            Path dir = Files.createTempDirectory("wildlife-test");
            FileManager fm = new FileManager();
            reg.save(fm, dir.resolve("coordinators.csv"));
            CoordinatorRegistry back = new CoordinatorRegistry();
            eq(0, back.load(fm, dir.resolve("coordinators.csv")).size());
            eq("Kamal Perera", back.find("RC001").getName());
            eq(0, new CoordinatorRegistry().load(fm, dir.resolve("none.csv")).size()); // missing file = nobody registered
        });

        test("Coordinator: bad CSV rows are skipped and reported", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Files.write(dir.resolve("c.csv"), Arrays.asList("coordinatorId,name,email,phone",
                    "RC001,Good Name,g@example.com,0771234567", "BAD1,Good Name,g@example.com,0771234567",
                    "RC002,Good Name,no-at-sign,0771234567", "RC001,Dup Name,d@example.com,0771234567"));
            CoordinatorRegistry reg = new CoordinatorRegistry();
            eq(3, reg.load(new FileManager(), dir.resolve("c.csv")).size());
            eq(1, reg.getAll().size());
        });

        // Test staff registration and access
        test("Staff: register gets ID ST001, ID format checked, unknown ID not found", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            StaffRegistry reg = new StaffRegistry(dir.resolve("staff.csv"));
            StaffMember a = reg.registerNew("Nimal Silva", "nimal@example.com", "0711234567");
            StaffMember b = reg.registerNew("Amali Perera", "amali@example.com", "0779876543");
            eq("ST001", a.getId());
            eq("ST002", b.getId());
            eq("ST001", StaffRegistry.validateId(" st001 ")); // normalised to upper case
            thrown(ValidationException.class, ErrorType.INVALID_STAFF, () -> StaffRegistry.validateId("XX1"));
            thrown(ValidationException.class, ErrorType.INVALID_STAFF, () -> StaffRegistry.validateId(""));
            check(reg.find("ST001") != null && reg.find("st002") != null, "registered IDs are found");
            check(reg.find("ST009") == null, "unknown ID is not found");
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> reg.registerNew("Bad1 Name", "x@example.com", "0711234567"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> reg.registerNew("Good Name", "x@example.com", "123"));
        });

        test("Staff: saved to staff.csv and loaded back; bad rows reported; staff may only report and view", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Path file = dir.resolve("staff.csv");
            StaffRegistry reg = new StaffRegistry(file);
            reg.registerNew("Nimal Silva", "nimal@example.com", "0711234567");
            reg.save();
            StaffRegistry back = new StaffRegistry(file);
            eq(0, back.load().size());
            eq("Nimal Silva", back.find("ST001").getName());
            eq("ST002", back.registerNew("Next Person", "n@example.com", "0711111111").getId()); // numbering continues
            eq(0, new StaffRegistry(dir.resolve("none.csv")).load().size()); // missing file = nobody registered
            Files.write(dir.resolve("bad.csv"), Arrays.asList("staffId,name,email,phone",
                    "ST001,Good Name,g@example.com,0771234567", "BAD1,Good Name,g@example.com,0771234567",
                    "ST002,Good Name,no-at-sign,0771234567", "ST001,Dup Name,d@example.com,0771234567"));
            StaffRegistry loaded = new StaffRegistry(dir.resolve("bad.csv"));
            eq(3, loaded.load().size());
            StaffMember m = loaded.find("ST001");
            check(m.canPerform(Action.REPORT_INCIDENT) && m.canPerform(Action.VIEW_INCIDENT), "can report and view");
            check(!m.canPerform(Action.ASSIGN_TEAM) && !m.canPerform(Action.REGISTER_TEAM)
                    && !m.canPerform(Action.UPDATE_STATUS) && !m.canPerform(Action.GENERATE_REPORT), "cannot assign, register, update or report");
        });

        // Test animal types and animal count
        test("Animal: bird, mammal, reptile and 'other' (one class for any other animal)", () -> {
            eq(8, AnimalFactory.create("bird", 1).getBaseUrgency());
            eq(4, AnimalFactory.create("reptile", 1).getBaseUrgency());
            eq(6, AnimalFactory.create("mammal", 1).getBaseUrgency());
            Animal other = AnimalFactory.create("Other", 3);
            check(other instanceof OtherAnimal, "other animals use OtherAnimal");
            eq(AnimalType.OTHER, other.getType());
            eq(5, other.getBaseUrgency());
            eq("general-handling", other.getRequiredSkill());
            thrown(ValidationException.class, ErrorType.INVALID_ANIMAL_TYPE, () -> AnimalFactory.create("amphibian", 1));
            thrown(ValidationException.class, ErrorType.INVALID_ANIMAL_TYPE, () -> AnimalFactory.create("", 1));
        });

        test("Animal count: 1 to 1000 accepted; outside that rejected; only the first 10 animals add to the score", () -> {
            eq(1, AnimalFactory.create("bird", 1).getCount());
            eq(AnimalFactory.MAX_ANIMALS, AnimalFactory.create("bird", AnimalFactory.MAX_ANIMALS).getCount());
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> AnimalFactory.create("bird", 0));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> AnimalFactory.create("bird", AnimalFactory.MAX_ANIMALS + 1));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> IncidentValidator.parseCount("1001"));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> IncidentValidator.parseCount("abc"));
            eq(1000, IncidentValidator.parseCount("1000"));
            PriorityCalculator calc = new PriorityCalculator();
            int one = calc.calculateScore(incident("C", new Bird(1), Condition.INJURED, "Road", false));
            int ten = calc.calculateScore(incident("A", new Bird(10), Condition.INJURED, "Road", false));
            int many = calc.calculateScore(incident("B", new Bird(400), Condition.INJURED, "Road", false));
            check(ten > one, "more animals raise the score up to the cap");
            eq(ten, many);
        });

        // Test equipment and team registration
        test("Equipment: must be comma separated; other formats are rejected", () -> {
            eq(2, TeamValidator.parseEquipment("ladder, animal carrier", ErrorType.INVALID_TEAM).size());
            eq(0, TeamValidator.parseEquipment("   ", ErrorType.INVALID_TEAM).size());
            eq(1, TeamValidator.parseEquipment("Ladder, LADDER", ErrorType.INVALID_TEAM).size());
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> TeamValidator.parseEquipment("ladder;rope", ErrorType.INVALID_TEAM));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> TeamValidator.parseEquipment("ladder,,rope", ErrorType.INVALID_TEAM));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> TeamValidator.parseEquipment("ladder, 123", ErrorType.INVALID_TEAM));
            thrown(ValidationException.class, ErrorType.INVALID_REPORT, () -> TeamValidator.parseEquipment("rope!", ErrorType.INVALID_REPORT));
        });

        test("Team registration: invalid or duplicate team ID is rejected", () -> {
            IncidentManager m = managerWithTeams();
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> TeamValidator.validateId("T9 bad!"));
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> TeamValidator.validateId(""));
            check(m.hasTeam("T1"), "existing team is found");
            thrown(ValidationException.class, ErrorType.INVALID_TEAM, () -> m.registerTeam(team("T1", TeamStatus.AVAILABLE, 1, AnimalType.BIRD)));
        });

        // Test table formatting
        test("Table: every line has the same width and shows headers and cells", () -> {
            String t = TextTable.render(Arrays.asList("RANK", "TEAM"),
                    Arrays.asList(Arrays.asList("1", "T001"), Arrays.asList("2", "Frog Squad")));
            String[] lines = t.split("\n");
            eq(6, lines.length);
            for (String l : lines) eq(lines[0].length(), l.length());
            check(t.contains("RANK") && t.contains("Frog Squad"), "headers and cells are shown");
        });

        test("Table: cells with several items are shown one per line and stay aligned", () -> {
            String t = TextTable.render(Arrays.asList("TEAM", "SKILLS"),
                    Arrays.asList(Arrays.asList("T001", "first-aid\nbird-handling"), Arrays.asList("T002", "first-aid")));
            String[] lines = t.split("\n");
            for (String l : lines) eq(lines[0].length(), l.length());
            check(t.contains("| first-aid") && t.contains("bird-handling"), "each item has its own line");
            eq(8, lines.length); // Checks the expected table layout
        });

        // Test automatic saving and status updates
        test("Saving: a new team and a new incident are written to the CSV files straight away", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Path teams = dir.resolve("teams.csv");
            Path incidents = dir.resolve("incidents.csv");
            FileManager files = new FileManager();
            IncidentManager m = new IncidentManager();
            m.registerTeam(team("T9", TeamStatus.AVAILABLE, 2, AnimalType.OTHER));
            m.saveData(files, teams, incidents);
            check(new String(Files.readAllBytes(teams)).contains("T9"), "team is in teams.csv");
            RescueIncident i = m.reportIncident(req("other", "trapped", "Garden Lane", "3", "no", "", "Sam", "0771234567"));
            m.saveData(files, teams, incidents);
            check(new String(Files.readAllBytes(incidents)).contains(i.getIncidentId()), "incident is in incidents.csv");
            IncidentManager again = new IncidentManager();
            eq(0, again.loadData(files, teams, incidents).size());
            eq(AnimalType.OTHER, again.getIncident(i.getIncidentId()).getAnimal().getType());
        });

        test("Status: assigned -> in progress -> completed frees the team; completed cannot change again", () -> {
            IncidentManager m = managerWithTeams();
            RescueIncident i = m.reportIncident(req("bird", "injured", "Rooftop", "1", "yes", "", "Sam", "0771234567"));
            String id = i.getIncidentId();
            m.assignTeam(id, "T1");
            eq(IncidentStatus.ASSIGNED, i.getStatus());
            eq(1, m.getTeam("T1").getCurrentLoad());
            check(IncidentStatus.ASSIGNED.nextStatuses().contains(IncidentStatus.IN_PROGRESS)
                    && IncidentStatus.ASSIGNED.nextStatuses().contains(IncidentStatus.COMPLETED), "assigned may move on");
            m.updateStatus(id, IncidentStatus.IN_PROGRESS);
            m.updateStatus(id, IncidentStatus.COMPLETED);
            eq(0, m.getTeam("T1").getCurrentLoad());
            thrown(ValidationException.class, ErrorType.INVALID_STATUS, () -> m.updateStatus(id, IncidentStatus.IN_PROGRESS));
        });

        // Test coordinator password rules and login
        test("Password rules: 6-64 characters, at least one letter and one digit, no spaces", () -> {
            eq("Abc123", CoordinatorValidator.validatePassword("Abc123"));
            for (String bad : new String[] {"", "Ab1", "abcdefgh", "12345678", "abc 1234", "a1" + new String(new char[70]).replace('\0', 'a')}) {
                thrown(ValidationException.class, ErrorType.INVALID_COORDINATOR, () -> CoordinatorValidator.validatePassword(bad));
            }
        });

        test("Coordinator password: saved with the account; login checks it; older accounts can set one", () -> {
            Path dir = Files.createTempDirectory("wildlife-test");
            Path file = dir.resolve("c.csv");
            FileManager fm = new FileManager();
            CoordinatorRegistry reg = new CoordinatorRegistry();
            RescueCoordinator c = reg.registerNew("Amy Lee", "amy@example.com", "0711111111", "Amy12345");
            eq("RC001", c.getId());
            check(reg.authenticate("rc001", "Amy12345") != null, "right password logs in");
            check(reg.authenticate("RC001", "wrong123") == null, "wrong password rejected");
            check(reg.authenticate("RC009", "Amy12345") == null, "unknown ID rejected");
            reg.save(fm, file);
            String text = new String(Files.readAllBytes(file));
            check(text.contains("Amy12345") && text.contains("coordinatorId,name,email,phone,password"), "file holds the password column");
            CoordinatorRegistry back = new CoordinatorRegistry();
            eq(0, back.load(fm, file).size());
            check(back.authenticate("RC001", "Amy12345") != null, "password still works after reload");
            Files.write(dir.resolve("old.csv"), Arrays.asList("coordinatorId,name,email,phone",
                    "RC001,Kamal Perera,k@example.com,0771234567"));
            CoordinatorRegistry old = new CoordinatorRegistry();
            eq(0, old.load(fm, dir.resolve("old.csv")).size());
            check(!old.find("RC001").hasPassword(), "older account has no password yet");
            check(old.authenticate("RC001", "anything1") == null, "cannot log in without a password");
            old.setPassword("RC001", "Kamal123");
            check(old.authenticate("RC001", "Kamal123") != null, "password can be set");
            thrown(ValidationException.class, ErrorType.INVALID_COORDINATOR, () -> old.setPassword("RC009", "x"));
            Files.write(dir.resolve("bad.csv"), Arrays.asList("coordinatorId,name,email,phone,password",
                    "RC001,Good Name,g@example.com,0771234567,weak"));
            eq(1, new CoordinatorRegistry().load(fm, dir.resolve("bad.csv")).size());
        });

        // Display the final test results
        System.out.println();
        System.out.println("........... TEST SUMMARY ..........");
        System.out.println("Successful tests : " + passed);
        System.out.println("Failed tests     : " + failures.size());

        if (!failures.isEmpty()) {
            System.out.println("\nTests that need attention:");

            for (String f : failures) {
                System.out.println("- " + f);
            }
        } else {
            System.out.println("\nAll tests completed successfully!");
        }

        System.out.println("..............................");

        System.exit(failures.isEmpty() ? 0 : 1);
    }

    // Helper methods for test data

    // Creates an IncidentManager with sample teams
    private static IncidentManager managerWithTeams() throws Exception {
        IncidentManager m = new IncidentManager();

        m.registerTeam(new RescueTeam("T1", "Bird Unit", Arrays.asList("A", "B"), set(AnimalType.BIRD),
                strings("bird-handling", "first-aid"), equip("ladder", "animal carrier"), TeamStatus.AVAILABLE, 1));

        m.registerTeam(new RescueTeam("T2", "Offline Unit", Arrays.asList("C"), set(AnimalType.BIRD, AnimalType.MAMMAL),
                strings("bird-handling", "mammal-handling", "first-aid"), equip("ladder"), TeamStatus.UNAVAILABLE, 2));

        m.registerTeam(new RescueTeam("T3", "Reptile Unit", Arrays.asList("D"), set(AnimalType.REPTILE),
                strings("reptile-handling"), equip("snake tongs"), TeamStatus.AVAILABLE, 2));

        return m;
    }

    // Creates a sample rescue team
    private static RescueTeam team(String id, TeamStatus status, int max, AnimalType type) {
        return new RescueTeam(id, "Test Team", Arrays.asList("Member"), set(type),
                strings(type.name().toLowerCase() + "-handling"), equip("animal carrier"), status, max);
    }

    // Creates a sample rescue incident
    private static RescueIncident incident(String id, Animal a, Condition c, String loc, boolean danger) {
        return new RescueIncident(id, a, c, loc, danger, new java.util.TreeSet<Equipment>(),
                new Reporter("Sam", "0771234567", "sam@example.com"), LocalDateTime.now());
    }

    // Creates a sample incident report request
    private static ReportRequest req(String type, String cond, String loc, String count, String danger,
                                     String special, String name, String contact) {
        return new ReportRequest(type, cond, loc, count, danger, special, name, contact, "sam@example.com");
    }

    // Creates a set of animal types
    private static Set<AnimalType> set(AnimalType... t) {
        return new HashSet<>(Arrays.asList(t));
    }

    // Creates a set of strings
    private static Set<String> strings(String... s) {
        return new HashSet<>(Arrays.asList(s));
    }

    // Creates a set of equipment
    private static Set<Equipment> equip(String... s) {
        Set<Equipment> out = new java.util.TreeSet<>();
        for (String e : s) {
            out.add(new Equipment(e));
        }
        return out;
    }

    // Helper methods for test assertions

    // Runs a test and records its result
    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failures.add(name + " -> " + t);
            System.out.println("[FAILED] " + name);
            System.out.println("        Reason: " + t.getMessage());
        }
    }

    // Checks whether a condition is true
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // Compares expected and actual values
    private static void eq(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    // Checks that the expected exception and error type are returned
    private static <T extends WildlifeRescueException> void thrown(Class<T> type, ErrorType errorType, Body body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t) && ((WildlifeRescueException) t).getType() == errorType) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + "/" + errorType + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + "/" + errorType + " but nothing was thrown");
    }

    // Checks that an exception to the expected class is thrown
    private static <T extends Throwable> void thrown(Class<T> type, Body body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
