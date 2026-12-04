package wildliferescue;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;
import wildliferescue.exception.WildlifeRescueException;
import wildliferescue.io.FileManager;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.CoordinatorRegistry;
import wildliferescue.service.StaffRegistry;
import wildliferescue.ui.ConsoleUI;
import wildliferescue.util.AppLogger;

/** Entry point. Usage: java -cp out wildliferescue.Main [dataFolder]   (default folder: data) */
public class Main {
    public static void main(String[] args) {
        Path dataDir = Paths.get(args.length > 0 ? args[0] : "data");
        Path teamsFile = dataDir.resolve("teams.csv");
        Path incidentsFile = dataDir.resolve("incidents.csv");
        Path coordinatorsFile = dataDir.resolve("coordinators.csv");
        Path reportFile = Paths.get("reports", "rescue_report.txt");

        IncidentManager manager = new IncidentManager();
        FileManager files = new FileManager();
        AppLogger.get(Main.class).info("Application started, data folder: " + dataDir.toAbsolutePath());
        try {
            List<String> notes = manager.loadData(files, teamsFile, incidentsFile);
            System.out.println("Data loaded from " + dataDir.toAbsolutePath());
            if (!notes.isEmpty()) {
                System.out.println("Some data could not be loaded:");
                for (String n : notes) System.out.println("  - " + n);
            }
        } catch (WildlifeRescueException e) {
            System.out.println("Could not load data: " + e.getMessage());
            System.out.println("Starting with empty data; new data will be saved to " + dataDir.toAbsolutePath());
        }
        CoordinatorRegistry coordinators = new CoordinatorRegistry();
        try {
            for (String note : coordinators.load(files, coordinatorsFile)) System.out.println("  - " + note);
        } catch (WildlifeRescueException e) {
            System.out.println("Could not load coordinators: " + e.getMessage());
        }
        StaffRegistry staff = new StaffRegistry(dataDir.resolve("staff.csv"));
        try {
            for (String note : staff.load()) System.out.println("  - " + note);
        } catch (WildlifeRescueException e) {
            System.out.println("Could not load staff: " + e.getMessage());
        }
        new ConsoleUI(new Scanner(System.in), System.out, manager, coordinators, staff, files,
                teamsFile, incidentsFile, coordinatorsFile, reportFile).run();
    }
}
