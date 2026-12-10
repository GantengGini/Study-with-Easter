package studybuddy;

import java.awt.GraphicsEnvironment;
import studybuddy.gui.MainFrame;
import studybuddy.web.WebApp;

/**
 * StudywithEaster - an AI-powered study companion for university students.
 * WIX1002 Fundamentals of Programming group assignment / FOP Hackathon
 * Track 1: Student Learning &amp; Education | SDG 4: Quality Education
 *
 * Entry point. Starts the web version on http://localhost:8080 by default.
 * Run with "--swing" for the desktop window or "--console" (or run
 * ConsoleApp) for the Scanner text-menu version.
 */
public class Main {

    /** Shared "about" text used by both frontends. */
    public static final String ABOUT_TEXT =
            "StudywithEaster helps students learn more effectively:\n"
            + " - Practise with quizzes and get instant marking and feedback.\n"
            + " - Ask an AI tutor to explain concepts and wrong answers at any time.\n"
            + " - Get a personalised study plan based on your own quiz results.\n"
            + " - Tutors build question banks faster with AI-drafted questions.\n\n"
            + "UN SDG 4 - Quality Education (Targets 4.3 and 4.4):\n"
            + " Not every student can afford private tuition. StudywithEaster gives every\n"
            + " student free, personalised, 24/7 learning support, and keeps working\n"
            + " offline (without AI) so no student is left without help.";

    /**
     * Starts the program.
     *
     * @param args "--swing", "--console", "--no-browser", or nothing for the web version
     */
    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0].toLowerCase() : "";
        if (mode.equals("--console")) {
            ConsoleApp.main(args);
        } else if (mode.equals("--swing") && !GraphicsEnvironment.isHeadless()) {
            MainFrame.launch(createBackend());
        } else {
            WebApp.launch(createBackend(), !mode.equals("--no-browser"));
        }
    }

    /**
     * Loads all data files and creates the backend objects shared by both frontends.
     *
     * @return a ready-to-use StudyService
     */
    public static StudyService createBackend() {
        DataStore store = new DataStore();
        store.loadAll();
        AIHelper ai = new AIHelper("config.txt");
        return new StudyService(store, ai);
    }
}
