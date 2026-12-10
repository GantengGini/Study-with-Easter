package studybuddy;

/**
 * Thrown when a user, subject or question that was asked for does not exist.
 */
public class RecordNotFoundException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public RecordNotFoundException(String message) {
        super(message);
    }
}
