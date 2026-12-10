package studybuddy;

/**
 * Parent class of every custom exception in StudyBuddy, so the GUI and the
 * console can catch all expected problems with one catch block when needed.
 */
public class StudyBuddyException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public StudyBuddyException(String message) {
        super(message);
    }
}
