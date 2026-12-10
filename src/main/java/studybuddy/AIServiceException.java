package studybuddy;

/**
 * Thrown by AIHelper when the AI service cannot be used: no API key, no
 * internet connection, a timeout or an error from the server. Callers catch
 * it, show a fallback message and keep the rest of the program working.
 */
public class AIServiceException extends StudyBuddyException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message human-readable description of the problem
     */
    public AIServiceException(String message) {
        super(message);
    }
}
