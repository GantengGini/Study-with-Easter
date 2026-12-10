package studybuddy;

/**
 * An essay question (for example an SPM-style karangan, article or Sejarah essay)
 * that students answer in the Essay Practice section.
 */
public class EssayPrompt {

    private String id;
    private String subjectCode;
    private String type;       // e.g. "Karangan Respons Terbuka", "Article"
    private int minWords;
    private int maxMarks;
    private String createdBy;
    private String source;     // MANUAL or AI
    private String text;       // may contain several lines

    /**
     * Creates an essay question.
     */
    public EssayPrompt(String id, String subjectCode, String type, int minWords, int maxMarks,
            String createdBy, String source, String text) {
        this.id = id;
        this.subjectCode = subjectCode;
        this.type = type;
        this.minWords = minWords;
        this.maxMarks = maxMarks;
        this.createdBy = createdBy;
        this.source = source;
        this.text = text;
    }

    public String getId() {
        return id;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public String getType() {
        return type;
    }

    public int getMinWords() {
        return minWords;
    }

    public int getMaxMarks() {
        return maxMarks;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getSource() {
        return source;
    }

    public String getText() {
        return text;
    }

    /**
     * @return one line for essays.txt:
     *         id|subjectCode|type|minWords|maxMarks|createdBy|source|encodedText
     */
    public String toFileString() {
        return id + "|" + subjectCode + "|" + type + "|" + minWords + "|" + maxMarks + "|"
                + createdBy + "|" + source + "|" + FileManager.encodeMultiline(text);
    }

    /**
     * Builds an EssayPrompt from one line of essays.txt.
     *
     * @throws InvalidInputException if a field is missing or a number is invalid
     */
    public static EssayPrompt fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 8) {
            throw new InvalidInputException("expected 8 fields but found " + p.length);
        }
        int minWords = InputHelper.parseIntInRange(p[3], 1, 5000);
        int maxMarks = InputHelper.parseIntInRange(p[4], 1, 100);
        return new EssayPrompt(p[0], p[1], p[2], minWords, maxMarks, p[5], p[6], FileManager.decodeMultiline(p[7]));
    }
}
