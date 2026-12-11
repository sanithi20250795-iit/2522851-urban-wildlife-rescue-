
package wildliferescue.validation;

// Stores incident report details before validation.
public class ReportRequest {

    private final String animalType;
    private final String condition;
    private final String location;
    private final String count;
    private final String immediateDanger;
    private final String specialRequirements;
    private final String reporterName;
    private final String reporterPhone;
    private final String reporterEmail;

    // Receives and stores the report information.
    public ReportRequest(String animalType, String condition, String location, String count,
                         String immediateDanger, String specialRequirements,
                         String reporterName, String reporterPhone, String reporterEmail) {
        this.animalType = animalType;
        this.condition = condition;
        this.location = location;
        this.count = count;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements;
        this.reporterName = reporterName;
        this.reporterPhone = reporterPhone;
        this.reporterEmail = reporterEmail;
    }

    // Returns the stored report details.
    public String getAnimalType() { return animalType; }
    public String getCondition() { return condition; }
    public String getLocation() { return location; }
    public String getCount() { return count; }
    public String getImmediateDanger() { return immediateDanger; }
    public String getSpecialRequirements() { return specialRequirements; }
    public String getReporterName() { return reporterName; }
    public String getReporterPhone() { return reporterPhone; }
    public String getReporterEmail() { return reporterEmail; }
}
