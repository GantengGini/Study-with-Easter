package studybuddy;

/**
 * One block of study time recorded by the focus timer
 * (for example a 25-minute Pomodoro on Physics).
 */
public class StudySession {

    private String username;
    private String subjectCode;
    private String method;     // POMODORO, CUSTOM, FEYNMAN, BLURTING
    private int minutes;
    private String date;       // yyyy-MM-dd
    private String time;       // HH:mm

    public StudySession(String username, String subjectCode, String method, int minutes, String date, String time) {
        this.username = username;
        this.subjectCode = subjectCode;
        this.method = method;
        this.minutes = minutes;
        this.date = date;
        this.time = time;
    }

    public String getUsername() {
        return username;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public String getMethod() {
        return method;
    }

    public int getMinutes() {
        return minutes;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    /** @return one line for study_sessions.txt: username|subjectCode|method|minutes|date|time */
    public String toFileString() {
        return username + "|" + subjectCode + "|" + method + "|" + minutes + "|" + date + "|" + time;
    }

    /**
     * Builds a StudySession from one line of study_sessions.txt.
     *
     * @throws InvalidInputException if a field is missing or invalid
     */
    public static StudySession fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 6) {
            throw new InvalidInputException("expected 6 fields but found " + p.length);
        }
        int minutes = InputHelper.parseIntInRange(p[3], 1, 1440);
        return new StudySession(p[0], p[1], p[2], minutes, p[4], p[5]);
    }
}
