package studybuddy;

/**
 * Spaced-repetition record (Leitner system) for one question a student got wrong.
 * Box 1 is reviewed the next day; every correct review moves the card up a box
 * and waits longer before showing it again. A card in the last box is mastered.
 */
public class ReviewCard {

    /** Days to wait before the next review, for boxes 1 to 4. */
    public static final int[] INTERVAL_DAYS = {1, 3, 7, 14};

    /** Box number meaning "mastered" (no more reviews). */
    public static final int MASTERED_BOX = INTERVAL_DAYS.length + 1;

    private String username;
    private String questionId;
    private int box;
    private String dueDate;   // yyyy-MM-dd

    public ReviewCard(String username, String questionId, int box, String dueDate) {
        this.username = username;
        this.questionId = questionId;
        this.box = box;
        this.dueDate = dueDate;
    }

    public String getUsername() {
        return username;
    }

    public String getQuestionId() {
        return questionId;
    }

    public int getBox() {
        return box;
    }

    public String getDueDate() {
        return dueDate;
    }

    public boolean isMastered() {
        return box >= MASTERED_BOX;
    }

    /** @return true if the card should be reviewed on the given date (yyyy-MM-dd) */
    public boolean isDue(String today) {
        return !isMastered() && dueDate.compareTo(today) <= 0;
    }

    /** The student got it wrong: back to box 1, due again on the given date. */
    public void markWrong(String due) {
        box = 1;
        dueDate = due;
    }

    /** The student got it right in a review: move up one box and wait longer. */
    public void markCorrect(String dueAfterInterval) {
        box++;
        dueDate = dueAfterInterval;
    }

    /** @return the waiting time in days after a correct answer in the current box */
    public int nextIntervalDays() {
        int index = Math.min(box, INTERVAL_DAYS.length) - 1;
        return INTERVAL_DAYS[Math.max(0, index)];
    }

    /** @return one line for review_cards.txt: username|questionId|box|dueDate */
    public String toFileString() {
        return username + "|" + questionId + "|" + box + "|" + dueDate;
    }

    /**
     * Builds a ReviewCard from one line of review_cards.txt.
     *
     * @throws InvalidInputException if a field is missing or invalid
     */
    public static ReviewCard fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 4) {
            throw new InvalidInputException("expected 4 fields but found " + p.length);
        }
        int box = InputHelper.parseIntInRange(p[2], 1, MASTERED_BOX);
        return new ReviewCard(p[0], p[1], box, p[3]);
    }
}
