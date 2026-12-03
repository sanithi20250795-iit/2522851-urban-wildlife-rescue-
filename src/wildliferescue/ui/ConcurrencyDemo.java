package wildliferescue.ui;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import wildliferescue.model.RescueIncident;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.BatchResult;
import wildliferescue.service.TeamMatch;
import wildliferescue.validation.ReportRequest;

/**
 * Demonstrates the three concurrent features required by the brief using a thread pool.
 * Coordinator-only, so priority scores are shown.
 */
public final class ConcurrencyDemo {
    private static final int THREADS = 4;

    private ConcurrencyDemo() { }

    /** Number of sample reports the demo submits (2 of them are deliberately invalid). */
    public static int sampleSize() { return sampleReports().size(); }

    public static void run(IncidentManager manager, PrintStream out) {
        List<ReportRequest> reports = sampleReports();
        out.println("\n[1] Processing " + reports.size() + " incoming reports on " + THREADS + " threads...");
        BatchResult batch = manager.processReportsConcurrently(reports, THREADS);
        for (String line : batch.getThreadLog()) out.println("    " + line);
        for (String error : batch.getErrors()) out.println("    REJECTED: " + error);
        out.println("    Created " + batch.getCreated().size() + ", rejected " + batch.getErrors().size() + ".");

        out.println("\n[2] Recalculating priorities of all incidents concurrently...");
        int n = manager.recalculatePrioritiesConcurrently(THREADS);
        out.println("    Recalculated " + n + " incident(s).");

        out.println("\n[3] Searching suitable teams for all pending incidents concurrently...");
        Map<String, List<TeamMatch>> results = manager.searchTeamsForPendingConcurrently(THREADS);
        for (Map.Entry<String, List<TeamMatch>> e : results.entrySet()) {
            StringBuilder teams = new StringBuilder();
            for (TeamMatch m : e.getValue()) {
                if (teams.length() > 0) teams.append(", ");
                teams.append(m.getTeam().getId());
            }
            out.println("    " + e.getKey() + " -> " + (teams.length() == 0 ? "no suitable team (stays pending)" : teams));
        }
        out.println("\nMost urgent incidents now:");
        int shown = 0;
        for (RescueIncident i : manager.getAllIncidents()) {
            if (shown++ == 5) break;
            out.println("    " + i);
        }
    }

    private static ReportRequest rep(String type, String cond, String loc, String count, String danger, String special, String name) {
        return new ReportRequest(type, cond, loc, count, danger, special, name, "0771234567", "demo@example.com");
    }

    private static List<ReportRequest> sampleReports() {
        List<ReportRequest> list = new ArrayList<>();
        list.add(rep("bird", "injured", "Rooftop of City Library", "2", "yes", "ladder", "Demo Alpha"));
        list.add(rep("mammal", "trapped", "Storm drain on Oak Street", "1", "no", "animal carrier", "Demo Bravo"));
        list.add(rep("reptile", "displaced", "Garden Lane", "1", "no", "", "Demo Charlie"));
        list.add(rep("bird", "abandoned", "Primary school playground", "4", "no", "animal carrier", "Demo Delta"));
        list.add(rep("mammal", "injured", "Highway 5 near the bridge", "3", "yes", "net", "Demo Echo"));
        list.add(rep("amphibian", "displaced", "Pond behind the market", "12", "no", "", "Demo Foxtrot"));
        list.add(rep("reptile", "trapped", "Warehouse Nine, Industrial Estate", "1", "yes", "snake tongs", "Demo Golf"));
        list.add(rep("mammal", "displaced", "Riverside Park", "2", "no", "", "Demo Hotel"));
        list.add(rep("bird", "injured", "", "1", "no", "", "Demo India"));       // invalid: no location
        list.add(rep("dragon", "injured", "Castle Road", "1", "no", "", "Demo Juliet")); // invalid: animal type
        return list;
    }
}
