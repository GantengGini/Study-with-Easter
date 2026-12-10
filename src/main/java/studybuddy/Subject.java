package studybuddy;

/**
 * A subject (course) that students can study and take quizzes on.
 * Each subject is owned by one tutor, who manages its question bank.
 */
public class Subject {

    private String code;
    private String name;
    private String description;
    private String tutorUsername;

    /**
     * @param code          short unique code, e.g. "PHY"
     * @param name          full subject name
     * @param description   short description used as context for the AI
     * @param tutorUsername username of the tutor who owns the subject
     */
    public Subject(String code, String name, String description, String tutorUsername) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.tutorUsername = tutorUsername;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getTutorUsername() {
        return tutorUsername;
    }

    public void setTutorUsername(String tutorUsername) {
        this.tutorUsername = tutorUsername;
    }

    /**
     * @return the record as one line for subjects.txt: code|name|description|tutorUsername
     */
    public String toFileString() {
        return FileManager.clean(code) + "|" + FileManager.clean(name) + "|"
                + FileManager.clean(description) + "|" + FileManager.clean(tutorUsername);
    }

    /**
     * Builds a Subject from one line of subjects.txt.
     *
     * @param line the line to parse
     * @return the subject
     * @throws InvalidInputException if the line does not have 4 fields
     */
    public static Subject fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 4) {
            throw new InvalidInputException("expected 4 fields but found " + p.length);
        }
        return new Subject(p[0], p[1], p[2], p[3]);
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
