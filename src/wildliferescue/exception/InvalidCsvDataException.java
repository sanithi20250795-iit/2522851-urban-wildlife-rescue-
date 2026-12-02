//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by Fernflower decompiler)
//

package wildliferescue.exception;

public class InvalidCsvDataException extends InvalidDataException {
    private static final long serialVersionUID = 1L;
    private final int lineNumber;

    public InvalidCsvDataException(String message, int lineNumber) {
        super(lineNumber > 0 ? "CSV line " + lineNumber + ": " + message : message);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return this.lineNumber;
    }
}
