import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Reporter extends Person {
    private final String reporterId;
    private final boolean staffMember;
    private final List<RescueIncident> reportedIncidents = new ArrayList<>();

    public Reporter(String reporterId, String name, String phone, String email, boolean staffMember) throws InvalidDataException {
        super(name, phone, email);
        if (getPhone().isEmpty() && getEmail().isEmpty())
            throw new InvalidDataException("Reporter contact details (phone or email) are required.");
        this.reporterId = reporterId;
        this.staffMember = staffMember;
    }
    public String getReporterId() { return reporterId; }
    public boolean isStaffMember() { return staffMember; }
    public void addReportedIncident(RescueIncident i) { reportedIncidents.add(i); }
    public List<RescueIncident> getReportedIncidents() { return Collections.unmodifiableList(reportedIncidents); }
    @Override public String getRole() { return staffMember ? "Reporter (staff)" : "Reporter (public)"; }
}
