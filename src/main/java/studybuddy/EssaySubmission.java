package studybuddy;

/**
 * A student's essay answer together with its mark and feedback.
 * The mark comes from the AI, or from the offline checker when the AI is unavailable.
 */
public class EssaySubmission {

    private String id;
    private String username;
    private String promptId;
    private String subjectCode;
    private String dateTime;
    private int wordCount;
    private int score;
    private int maxMarks;
    private String source;     // AI or OFFLINE
    private String essay;      // may contain several lines
    private String feedback;   // may contain several lines
    private int tutorScore = -1;       // -1 = not reviewed by a tutor yet
    private String tutorComment = "";

    /**
     * Creates an essay submission record.
     */
    public EssaySubmission(String id, String username, String promptId, String subjectCode, String dateTime,
            int wordCount, int score, int maxMarks, String source, String essay, String feedback) {
        this.id = id;
        this.username = username;
        this.promptId = promptId;
        this.subjectCode = subjectCode;
        this.dateTime = dateTime;
        this.wordCount = wordCount;
        this.score = score;
        this.maxMarks = maxMarks;
        this.source = source;
        this.essay = essay;
        this.feedback = feedback;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPromptId() {
        return promptId;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public String getDateTime() {
        return dateTime;
    }

    public int getWordCount() {
        return wordCount;
    }

    public int getScore() {
        return score;
    }

    public int getMaxMarks() {
        return maxMarks;
    }

    public String getSource() {
        return source;
    }

    public String getEssay() {
        return essay;
    }

    public String getFeedback() {
        return feedback;
    }

    public int getTutorScore() {
        return tutorScore;
    }

    public String getTutorComment() {
        return tutorComment;
    }

    /** @return true once a tutor has given their own mark */
    public boolean isTutorReviewed() {
        return tutorScore >= 0;
    }

    /** Records the tutor's own mark and comment. */
    public void setTutorReview(int score, String comment) {
        this.tutorScore = score;
        this.tutorComment = comment;
    }

    /** @return the mark as a percentage */
    public double getPercentage() {
        return maxMarks == 0 ? 0 : score * 100.0 / maxMarks;
    }

    /**
     * @return one line for essay_submissions.txt:
     *         id|username|promptId|subjectCode|dateTime|wordCount|score|maxMarks|source|essay|feedback|tutorScore|tutorComment
     */
    public String toFileString() {
        return id + "|" + username + "|" + promptId + "|" + subjectCode + "|" + dateTime + "|" + wordCount + "|"
                + score + "|" + maxMarks + "|" + source + "|" + FileManager.encodeMultiline(essay) + "|"
                + FileManager.encodeMultiline(feedback) + "|" + tutorScore + "|" + FileManager.encodeMultiline(tutorComment);
    }

    /**
     * Builds an EssaySubmission from one line of essay_submissions.txt.
     *
     * @throws InvalidInputException if a field is missing or a number is invalid
     */
    public static EssaySubmission fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 11) {
            throw new InvalidInputException("expected 11 fields but found " + p.length);
        }
        int words = InputHelper.parseIntInRange(p[5], 0, 100000);
        int maxMarks = InputHelper.parseIntInRange(p[7], 1, 100);
        int score = InputHelper.parseIntInRange(p[6], 0, maxMarks);
        EssaySubmission e = new EssaySubmission(p[0], p[1], p[2], p[3], p[4], words, score, maxMarks, p[8],
                FileManager.decodeMultiline(p[9]), FileManager.decodeMultiline(p[10]));
        if (p.length >= 13 && !p[11].equals("-1")) {
            e.setTutorReview(InputHelper.parseIntInRange(p[11], 0, maxMarks), FileManager.decodeMultiline(p[12]));
        }
        return e;
    }
}
