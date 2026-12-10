package studybuddy;

/**
 * Thrown when adding a record whose unique key already exists, for example a
 * username or subject code that is already taken.
 */
public class DuplicateRecordException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public DuplicateRecordException(String message) {
        super(message);
    }
}
