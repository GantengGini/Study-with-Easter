package studybuddy;

/**
 * A personalised study plan saved by a student. The plan text is created by
 * the AI, or by the offline planner when the AI is unavailable.
 */
public class StudyPlan {

    private String username;
    private String createdAt;
    private String source;    // AI or OFFLINE
    private int days;
    private String planText;  // may contain several lines

    /**
     * Creates a study plan record.
     */
    public StudyPlan(String username, String createdAt, String source, int days, String planText) {
        this.username = username;
        this.createdAt = createdAt;
        this.source = source;
        this.days = days;
        this.planText = planText;
    }

    public String getUsername() {
        return username;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getSource() {
        return source;
    }

    public int getDays() {
        return days;
    }

    public String getPlanText() {
        return planText;
    }

    /**
     * @return one line for studyplans.txt: username|createdAt|source|days|encodedPlanText
     *         (new lines in the plan are stored as \n)
     */
    public String toFileString() {
        return username + "|" + createdAt + "|" + source + "|" + days + "|"
                + FileManager.encodeMultiline(planText);
    }

    /**
     * Builds a StudyPlan from one line of studyplans.txt.
     *
     * @param line the line to parse
     * @return the study plan
     * @throws InvalidInputException if a field is missing or days is invalid
     */
    public static StudyPlan fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 5) {
            throw new InvalidInputException("expected 5 fields but found " + p.length);
        }
        int days = InputHelper.parseIntInRange(p[3], 1, 365);
        return new StudyPlan(p[0], p[1], p[2], days, FileManager.decodeMultiline(p[4]));
    }
}
