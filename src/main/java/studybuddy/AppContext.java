package studybuddy;

/**
 * Groups the objects shared by every console menu (the backend service and
 * keyboard input) so they can be passed around as one parameter. Also holds
 * small console helpers used by several roles.
 */
public class AppContext {

    private final StudyService service;
    private final InputHelper input;

    /**
     * @param service backend service (business rules, data and AI)
     * @param input   keyboard input helper
     */
    public AppContext(StudyService service, InputHelper input) {
        this.service = service;
        this.input = input;
    }

    public StudyService getService() {
        return service;
    }

    public DataStore getStore() {
        return service.getStore();
    }

    public InputHelper getInput() {
        return input;
    }

    /**
     * Prints a numbered table of subjects.
     *
     * @param list subjects to show
     */
    public void printSubjects(Subject[] list) {
        if (list.length == 0) {
            System.out.println("No subjects available.");
            return;
        }
        System.out.printf("%-4s %-9s %-30s %-12s %s%n", "No.", "Code", "Name", "Tutor", "Questions");
        for (int i = 0; i < list.length; i++) {
            Subject s = list[i];
            System.out.printf("%-4d %-9s %-30s %-12s %d%n", i + 1, s.getCode(), s.getName(),
                    s.getTutorUsername(), getStore().countQuestions(s.getCode()));
        }
    }

    /** Overloaded version that prints every subject. */
    public void printSubjects() {
        printSubjects(getStore().getAllSubjects());
    }

    /**
     * Lets the user pick one subject from a list by number.
     *
     * @return the chosen subject, or null if the user entered 0 or the list is empty
     */
    public Subject chooseSubject(Subject[] list) {
        if (list.length == 0) {
            System.out.println("No subjects available.");
            return null;
        }
        printSubjects(list);
        int choice = input.readInt("Choose a subject number (0 to cancel): ", 0, list.length);
        if (choice == 0) {
            return null;
        }
        return list[choice - 1];
    }

    /** Overloaded version that chooses from every subject. */
    public Subject chooseSubject() {
        return chooseSubject(getStore().getAllSubjects());
    }

    /** Prints a custom exception as a friendly error message. */
    public static void printError(StudyBuddyException e) {
        System.out.println("Error: " + e.getMessage());
    }

    /**
     * Prints an AI reply inside a simple box so it stands out.
     */
    public static void printAIBox(String title, String text) {
        String line = "=".repeat(64);
        System.out.println();
        System.out.println(line);
        System.out.println(" " + title);
        System.out.println(line);
        System.out.println(text);
        System.out.println(line);
    }

    /**
     * Prints the standard fallback message when the AI is unavailable.
     */
    public static void printAIFallback(AIServiceException e) {
        System.out.println();
        System.out.println("[AI unavailable] Sorry, the AI feature cannot be used right now: " + e.getMessage());
        System.out.println("The rest of StudywithEaster still works normally. Showing an offline alternative instead.");
    }
}
