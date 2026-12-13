package wildliferescue.exception;

// Defines the categories of errors used throughout the system.
public enum ErrorType {

    // Validation errors
    INVALID_REPORT,
    INVALID_ANIMAL_TYPE,
    INVALID_PRIORITY,
    INVALID_COORDINATOR,
    INVALID_STAFF,
    INVALID_TEAM,
    INVALID_STATUS,
    MISSING_LOCATION,

    // Not-found errors
    TEAM_NOT_FOUND,
    INCIDENT_NOT_FOUND,

    // File-related errors
    FILE_ERROR,
    INVALID_CSV,

    // Assignment errors
    TEAM_UNAVAILABLE,
    TEAM_INCOMPATIBLE,
    MISSING_EQUIPMENT,
    DUPLICATE_INCIDENT
}
