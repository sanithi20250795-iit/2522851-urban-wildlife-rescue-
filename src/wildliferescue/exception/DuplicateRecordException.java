//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by Fernflower decompiler)
//

package wildliferescue.exception;

public class DuplicateRecordException extends RescueException {
    private static final long serialVersionUID = 1L;
    private final String recordType;
    private final String recordId;

    public DuplicateRecordException(String recordType, String recordId) {
        super("Duplicate " + recordType + " ID: " + recordId + " already exists.");
        this.recordType = recordType;
        this.recordId = recordId;
    }

    public String getRecordType() {
        return this.recordType;
    }

    public String getRecordId() {
        return this.recordId;
    }
}
