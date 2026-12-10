package studybuddy;

/**
 * A multiple-choice question (options A to D) that belongs to a subject.
 * Questions are written by tutors manually or generated with the AI.
 */
public class Question {

    /** Valid answer letters. */
    public static final String LETTERS = "ABCD";

    private String id;
    private String subjectCode;
    private String text;
    private String[] options;      // plain array of exactly 4 options
    private char answer;           // 'A' to 'D'
    private String difficulty;     // EASY, MEDIUM or HARD
    private String createdBy;
    private String source;         // MANUAL or AI

    /**
     * Creates a question.
     */
    public Question(String id, String subjectCode, String text, String optionA, String optionB,
            String optionC, String optionD, char answer, String difficulty, String createdBy, String source) {
        this.id = id;
        this.subjectCode = subjectCode;
        this.text = text;
        this.options = new String[]{optionA, optionB, optionC, optionD};
        this.answer = Character.toUpperCase(answer);
        this.difficulty = difficulty;
        this.createdBy = createdBy;
        this.source = source;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public String getText() {
        return text;
    }

    public char getAnswer() {
        return answer;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getSource() {
        return source;
    }

    /**
     * @param letter 'A' to 'D'
     * @return the option text for that letter
     */
    public String getOption(char letter) {
        int index = LETTERS.indexOf(Character.toUpperCase(letter));
        if (index < 0) {
            return "";
        }
        return options[index];
    }

    /**
     * @param letter the letter the student chose
     * @return true if it is the correct answer
     */
    public boolean isCorrect(char letter) {
        return Character.toUpperCase(letter) == answer;
    }

    /**
     * Prints the question with a number, used during a quiz.
     *
     * @param number question number in the quiz
     */
    public void display(int number) {
        System.out.println();
        System.out.println("Q" + number + ". [" + difficulty + "] " + text);
        for (int i = 0; i < options.length; i++) {
            System.out.println("   " + LETTERS.charAt(i) + ") " + options[i]);
        }
    }

    /**
     * Overloaded version that prints the question together with its answer
     * (used by tutors when reviewing the question bank).
     */
    public void display() {
        System.out.println();
        System.out.println(id + " [" + subjectCode + ", " + difficulty + ", " + source + "] " + text);
        for (int i = 0; i < options.length; i++) {
            System.out.println("   " + LETTERS.charAt(i) + ") " + options[i]);
        }
        System.out.println("   Answer: " + answer);
    }

    /**
     * @return one line for questions.txt:
     *         id|subjectCode|text|A|B|C|D|answer|difficulty|createdBy|source
     */
    public String toFileString() {
        return id + "|" + subjectCode + "|" + FileManager.clean(text) + "|"
                + FileManager.clean(options[0]) + "|" + FileManager.clean(options[1]) + "|"
                + FileManager.clean(options[2]) + "|" + FileManager.clean(options[3]) + "|"
                + answer + "|" + difficulty + "|" + createdBy + "|" + source;
    }

    /**
     * Builds a Question from one line of questions.txt.
     *
     * @param line the line to parse
     * @return the question
     * @throws InvalidInputException if a field is missing or the answer is not A-D
     */
    public static Question fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 11) {
            throw new InvalidInputException("expected 11 fields but found " + p.length);
        }
        if (p[7].length() != 1 || LETTERS.indexOf(p[7].toUpperCase().charAt(0)) < 0) {
            throw new InvalidInputException("answer must be A, B, C or D but was '" + p[7] + "'");
        }
        return new Question(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7].charAt(0), p[8], p[9], p[10]);
    }
}
