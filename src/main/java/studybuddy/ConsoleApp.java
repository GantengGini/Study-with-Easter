package studybuddy;

import java.util.Scanner;

/**
 * Text-menu (console) version of StudywithEaster. It reads input with Scanner and
 * uses exactly the same backend (StudyService, DataStore, AIHelper) as the
 * Swing GUI. Run it with "Run File" on this class, or "Main --console".
 */
public class ConsoleApp {

    private static final int MAX_LOGIN_TRIES = 3;

    /**
     * Starts the console version.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("   StudywithEaster - your AI-powered study companion (text mode)");
        System.out.println("   WIX1002 FOP Hackathon | Team: Seia n friends");
        System.out.println("==========================================================");

        StudyService service = Main.createBackend();
        InputHelper input = new InputHelper(new Scanner(System.in));
        AppContext ctx = new AppContext(service, input);

        if (service.getAI().isConfigured()) {
            System.out.println("AI features: ON (model " + service.getAI().getModel() + ")");
        } else {
            System.out.println("AI features: OFFLINE - no API key in config.txt. Offline fallbacks will be used.");
        }

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("=============== MAIN MENU ===============");
            System.out.println("1. Login");
            System.out.println("2. Register as a new student");
            System.out.println("3. About StudywithEaster");
            System.out.println("0. Exit");
            int choice = input.readInt("Enter choice: ", 0, 3);
            switch (choice) {
                case 1:
                    User user = login(ctx);
                    if (user != null) {
                        user.showMenu(ctx);   // polymorphism: Student, Tutor or Admin menu
                        service.logout();
                    }
                    break;
                case 2:
                    registerStudent(ctx);
                    break;
                case 3:
                    System.out.println();
                    System.out.println(Main.ABOUT_TEXT);
                    break;
                default:
                    service.getStore().saveAll();
                    System.out.println("All data saved. Thank you for using StudywithEaster. Goodbye!");
                    running = false;
            }
        }
    }

    /**
     * Asks for username and password, allowing up to 3 tries (do-while loop).
     *
     * @return the logged-in user, or null if login failed
     */
    private static User login(AppContext ctx) {
        int tries = 0;
        do {
            String username = ctx.getInput().readNonEmpty("Username: ");
            String password = ctx.getInput().readLine("Password: ");
            try {
                User user = ctx.getService().login(username, password);
                System.out.println("Welcome, " + user.getFullName() + " (" + user.getRole() + ")!");
                return user;
            } catch (AuthenticationException e) {
                tries++;
                System.out.println("Error: " + e.getMessage() + " Attempts left: " + (MAX_LOGIN_TRIES - tries));
            }
        } while (tries < MAX_LOGIN_TRIES);
        System.out.println("Too many failed attempts. Returning to the main menu.");
        return null;
    }

    /** Lets a new student create their own account. */
    private static void registerStudent(AppContext ctx) {
        InputHelper in = ctx.getInput();
        System.out.println("--- Student registration ---");
        String username = in.readNonEmpty("Username (3-20 letters/digits/_): ");
        String password = in.readNonEmpty("Password (min 6 characters): ");
        String name = in.readNonEmpty("Full name: ");
        String programme = in.readNonEmpty("Programme (e.g. Computer Science): ");
        try {
            ctx.getService().registerStudent(username, password, name, programme);
            System.out.println("Registration successful! You can now log in as '" + username + "'.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }
}
