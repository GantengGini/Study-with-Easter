package studybuddy;

/**
 * The result of one quiz taken by a student.
 */
public class QuizAttempt {

    private String id;
    private String username;
    private String subjectCode;
    private int score;
    private int total;
    private String dateTime;
    private String wrongQuestionIds;   // comma-separated question IDs, may be empty

    /**
     * Creates a quiz attempt record.
     */
    public QuizAttempt(String id, String username, String subjectCode, int score, int total,
            String dateTime, String wrongQuestionIds) {
        this.id = id;
        this.username = username;
        this.subjectCode = subjectCode;
        this.score = score;
        this.total = total;
        this.dateTime = dateTime;
        this.wrongQuestionIds = wrongQuestionIds;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public int getScore() {
        return score;
    }

    public int getTotal() {
        return total;
    }

    public String getDateTime() {
        return dateTime;
    }

    public String getWrongQuestionIds() {
        return wrongQuestionIds;
    }

    /**
     * @return score as a percentage from 0 to 100
     */
    public double getPercentage() {
        if (total == 0) {
            return 0;
        }
        return score * 100.0 / total;
    }

    /**
     * @return one line for attempts.txt: id|username|subjectCode|score|total|dateTime|wrongIds
     */
    public String toFileString() {
        return id + "|" + username + "|" + subjectCode + "|" + score + "|" + total + "|"
                + dateTime + "|" + wrongQuestionIds;
    }

    /**
     * Builds a QuizAttempt from one line of attempts.txt.
     *
     * @param line the line to parse
     * @return the attempt
     * @throws InvalidInputException if a field is missing or a number is invalid
     */
    public static QuizAttempt fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 7) {
            throw new InvalidInputException("expected 7 fields but found " + p.length);
        }
        int score = InputHelper.parseIntInRange(p[3], 0, 1000);
        int total = InputHelper.parseIntInRange(p[4], 1, 1000);
        return new QuizAttempt(p[0], p[1], p[2], score, total, p[5], p[6]);
    }
}
