package studybuddy;

/**
 * A countdown created by a student to an event they name,
 * for example "SPM Bahasa Melayu paper" on 2027-11-03.
 */
public class Countdown {

    private String id;
    private String username;
    private String title;
    private String date;   // yyyy-MM-dd

    public Countdown(String id, String username, String title, String date) {
        this.id = id;
        this.username = username;
        this.title = title;
        this.date = date;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getTitle() {
        return title;
    }

    public String getDate() {
        return date;
    }

    /** @return one line for countdowns.txt: id|username|title|date */
    public String toFileString() {
        return id + "|" + username + "|" + title + "|" + date;
    }

    /**
     * Builds a Countdown from one line of countdowns.txt.
     *
     * @throws InvalidInputException if a field is missing
     */
    public static Countdown fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 4 || p[3].length() != 10) {
            throw new InvalidInputException("expected id|username|title|yyyy-MM-dd");
        }
        return new Countdown(p[0], p[1], p[2], p[3]);
    }
}
