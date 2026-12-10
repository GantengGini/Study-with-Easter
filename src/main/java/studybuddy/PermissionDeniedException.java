package studybuddy;

/**
 * Thrown when a user tries an action that a business rule forbids, for example
 * a tutor deleting a question in another tutor's subject, or deleting the last admin.
 */
public class PermissionDeniedException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public PermissionDeniedException(String message) {
        super(message);
    }
}
