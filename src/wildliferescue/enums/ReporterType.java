package wildliferescue.enums;

import wildliferescue.exception.InvalidDataException;

public enum ReporterType {
    MEMBER_OF_PUBLIC("Member of Public"),
    ORGANISATION_STAFF("Organisation Staff");

    private final String displayName;

    private ReporterType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public static ReporterType fromString(String text) throws InvalidDataException {
        if (text != null && !text.trim().isEmpty()) {
            String value = text.trim();
            String normalised = value.toUpperCase().replace(' ', '_');
            if (!normalised.equals("PUBLIC") && !normalised.equals("MEMBER_OF_PUBLIC")) {
                if (!normalised.equals("STAFF") && !normalised.equals("ORGANISATION_STAFF") && !normalised.equals("ORGANIZATION_STAFF")) {
                    throw new InvalidDataException("Invalid reporter type '" + value + "'. Accepted: public, staff.");
                } else {
                    return ORGANISATION_STAFF;
                }
            } else {
                return MEMBER_OF_PUBLIC;
            }
        } else {
            throw new InvalidDataException("Reporter type is missing. Accepted: public, staff.");
        }
    }

    public String toString() {
        return this.displayName;
    }
}
