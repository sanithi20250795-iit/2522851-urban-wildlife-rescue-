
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

public class Main {
    public static void main(String[] args) {

        // Set up paths for application data and reports
        Path dataDir = Paths.get(args.length > 0 ? args[0] : "data");
        Path teamsFile = dataDir.resolve("teams.csv");
        Path incidentsFile = dataDir.resolve("incidents.csv");
        Path coordinatorsFile = dataDir.resolve("coordinators.csv");
        Path reportFile = Paths.get("reports", "rescue_report.txt");

        // Create the main application objects
        IncidentManager manager = new IncidentManager();
        FileManager files = new FileManager();

        AppLogger.get(Main.class).info(
                "Wildlife Rescue application started. Data location: "
                        + dataDir.toAbsolutePath());

        // Load team and incident information
        try {
            List<String> notes = manager.loadData(files, teamsFile, incidentsFile);

            System.out.println("Data successfully loaded from "
                    + dataDir.toAbsolutePath());

            if (!notes.isEmpty()) {
                System.out.println("Some records were skipped during loading:");
                for (String n : notes) {
                    System.out.println("  - " + n);
                }
            }

        } catch (WildlifeRescueException e) {
            System.out.println("Error loading application data: " + e.getMessage());
            System.out.println("The application will continue with empty data. "
                    + "New data will be stored in " + dataDir.toAbsolutePath());
        }

        // Load coordinator details
        CoordinatorRegistry coordinators = new CoordinatorRegistry();

        try {
            for (String note : coordinators.load(files, coordinatorsFile)) {
                System.out.println("  - " + note);
            }
        } catch (WildlifeRescueException e) {
            System.out.println("Unable to load coordinator details: " + e.getMessage());
        }

        // Load staff information
        StaffRegistry staff = new StaffRegistry(dataDir.resolve("staff.csv"));

        try {
            for (String note : staff.load()) {
                System.out.println("  - " + note);
            }
        } catch (WildlifeRescueException e) {
            System.out.println("Unable to load staff details: " + e.getMessage());
        }

        // Start the console interface
        new ConsoleUI(new Scanner(System.in), System.out, manager,
                coordinators, staff, files,
                teamsFile, incidentsFile, coordinatorsFile, reportFile).run();
    }
}
