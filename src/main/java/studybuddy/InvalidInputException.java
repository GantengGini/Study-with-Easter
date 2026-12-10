package studybuddy;

/**
 * Thrown when user input is invalid (empty field, number out of range, bad
 * username or password) or when a line in a data file is badly formatted.
 */
public class InvalidInputException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public InvalidInputException(String message) {
        super(message);
    }
}
