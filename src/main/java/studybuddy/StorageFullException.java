package studybuddy;

/**
 * Thrown when a plain array in DataStore is full and no more records can be added.
 */
public class StorageFullException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public StorageFullException(String message) {
        super(message);
    }
}
