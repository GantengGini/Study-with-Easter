package studybuddy;

/**
 * Thrown when a login fails or the current password typed when changing a
 * password is wrong.
 */
public class AuthenticationException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public AuthenticationException(String message) {
        super(message);
    }
}
