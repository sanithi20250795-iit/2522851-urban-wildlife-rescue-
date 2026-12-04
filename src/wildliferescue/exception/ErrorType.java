package wildliferescue.exception;

/** The specific kind of problem behind a {@link WildlifeRescueException}. */
public enum ErrorType {
    // ValidationException
    INVALID_REPORT,
    INVALID_ANIMAL_TYPE,
    INVALID_PRIORITY,
    INVALID_COORDINATOR,
    INVALID_TEAM,
    INVALID_STATUS,
    MISSING_LOCATION,
    // NotFoundException
    TEAM_NOT_FOUND,
    INCIDENT_NOT_FOUND,
    // DataFileException
    FILE_ERROR,
    INVALID_CSV,
    // AssignmentException
    TEAM_UNAVAILABLE,
    TEAM_INCOMPATIBLE,
    MISSING_EQUIPMENT,
    DUPLICATE_INCIDENT,
    INVALID_STAFF,
}
