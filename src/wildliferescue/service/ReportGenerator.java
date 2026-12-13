package wildliferescue.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import wildliferescue.enums.IncidentStatus;
import wildliferescue.model.RescueIncident;

public class ReportGenerator {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String generate(List<RescueIncident> sortedIncidents) {
        StringBuilder sb = new StringBuilder();

        sb.append("URBAN WILDLIFE RESCUE REPORT\n");
        sb.append("Generated on: ").append(LocalDateTime.now().format(FORMAT)).append("\n");
        sb.append("...................................................................\n\n");

        // Groups incidents according to their current status.
        section(sb, "COMPLETED INCIDENTS", sortedIncidents, IncidentStatus.COMPLETED);
        section(sb, "IN PROGRESS / ASSIGNED INCIDENTS", sortedIncidents,
                IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS);
        section(sb, "PENDING INCIDENTS (awaiting a team)", sortedIncidents,
                IncidentStatus.REPORTED, IncidentStatus.PENDING_ASSIGNMENT);

        long completed = count(sortedIncidents, IncidentStatus.COMPLETED);
        long pending = count(sortedIncidents,
                IncidentStatus.REPORTED, IncidentStatus.PENDING_ASSIGNMENT);

        sb.append("SUMMARY\n");
        sb.append("  Total incidents : ").append(sortedIncidents.size()).append("\n");
        sb.append("  Completed       : ").append(completed).append("\n");
        sb.append("  Pending         : ").append(pending).append("\n");
        sb.append("  Active          : ").append(sortedIncidents.size() - completed - pending).append("\n");

        return sb.toString();
    }

    // Adds incidents matching the selected statuses.
    private void section(StringBuilder sb, String title,
                         Collection<RescueIncident> all, IncidentStatus... statuses) {
        sb.append(title).append("\n");
        boolean any = false;

        for (RescueIncident i : all) {
            if (matches(i, statuses)) {
                any = true;
                sb.append("  ").append(i)
                        .append(i.getAssignedTeamId() == null
                                ? "" : "  [Team " + i.getAssignedTeamId() + "]")
                        .append("\n");
            }
        }

        if (!any) sb.append("  No incidents found.\n");
        sb.append("\n");
    }

    private long count(Collection<RescueIncident> all, IncidentStatus... statuses) {
        long n = 0;

        for (RescueIncident i : all) {
            if (matches(i, statuses)) n++;
        }

        return n;
    }

    private boolean matches(RescueIncident i, IncidentStatus[] statuses) {
        for (IncidentStatus s : statuses) {
            if (i.getStatus() == s) return true;
        }

        return false;
    }
}