package studybuddy;

/**
 * An administrator account. Admins manage users and subjects, view the AI
 * log and generate a system summary report.
 */
public class Admin extends User {

    /**
     * @param username     login name
     * @param passwordHash hashed password
     * @param fullName     display name
     */
    public Admin(String username, String passwordHash, String fullName) {
        super(username, passwordHash, fullName);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    protected String getExtraField() {
        return "-";
    }

    @Override
    public String getProfileSummary() {
        return super.getProfileSummary() + " (administrator)";
    }

    @Override
    public String getDetails() {
        return "Administrator";
    }

    @Override
    public String[] getFeatureList() {
        return new String[]{"Users", "Subjects", "System Report", "AI Log", "Account"};
    }

    /**
     * Admin text menu loop (console version).
     */
    @Override
    public void showMenu(AppContext ctx) {
        InputHelper in = ctx.getInput();
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println();
            System.out.println("========== ADMIN MENU (" + fullName + ") ==========");
            System.out.println("1. List all users");
            System.out.println("2. Create a user account");
            System.out.println("3. Delete a user account");
            System.out.println("4. Reset a user's password");
            System.out.println("5. List all subjects");
            System.out.println("6. Reassign a subject to another tutor");
            System.out.println("7. Delete a subject (and its questions)");
            System.out.println("8. System summary report (saved to file)");
            System.out.println("9. View recent AI log entries");
            System.out.println("10. Change my password");
            System.out.println("0. Logout");
            int choice = in.readInt("Enter choice: ", 0, 10);
            switch (choice) {
                case 1:
                    listUsers(ctx);
                    break;
                case 2:
                    createUser(ctx);
                    break;
                case 3:
                    deleteUser(ctx);
                    break;
                case 4:
                    resetPassword(ctx);
                    break;
                case 5:
                    ctx.printSubjects();
                    break;
                case 6:
                    reassignSubject(ctx);
                    break;
                case 7:
                    deleteSubject(ctx);
                    break;
                case 8:
                    String report = ReportGenerator.buildSystemReport(ctx.getStore());
                    System.out.println(report);
                    System.out.println("Report saved to " + ReportGenerator.saveReport("system", report));
                    break;
                case 9:
                    System.out.println(ReportGenerator.readRecentAILog(40));
                    break;
                case 10:
                    changePassword(ctx);
                    break;
                default:
                    loggedIn = false;
                    System.out.println("Logged out.");
            }
            if (loggedIn) {
                in.pause();
            }
        }
    }

    /** Prints every account (polymorphic getProfileSummary call). */
    private void listUsers(AppContext ctx) {
        DataStore store = ctx.getStore();
        System.out.printf("%-12s %-22s %-8s %s%n", "Username", "Full name", "Role", "Details");
        for (int i = 0; i < store.getUserCount(); i++) {
            System.out.println(store.getUser(i).getProfileSummary());
        }
        System.out.println("Total: " + store.getUserCount() + " user(s).");
    }

    /** Creates a Student, Tutor or Admin account. */
    private void createUser(AppContext ctx) {
        InputHelper in = ctx.getInput();
        System.out.println("Role: 1. Student  2. Tutor  3. Admin");
        String role = StudyService.ROLES[in.readInt("Choose role: ", 1, 3) - 1];
        String newUsername = in.readNonEmpty("Username (3-20 letters/digits/_): ");
        String password = in.readNonEmpty("Password (min 6 characters): ");
        String name = in.readNonEmpty("Full name: ");
        String extra = "-";
        if (role.equals("STUDENT")) {
            extra = in.readNonEmpty("Programme: ");
        } else if (role.equals("TUTOR")) {
            extra = in.readNonEmpty("Department: ");
        }
        try {
            User user = ctx.getService().createUser(role, newUsername, password, name, extra);
            System.out.println(user.getRole() + " account '" + user.getUsername() + "' created.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Deletes an account (rules are enforced in StudyService.deleteUser). */
    private void deleteUser(AppContext ctx) {
        String target = ctx.getInput().readNonEmpty("Username to delete: ");
        if (!ctx.getInput().confirm("Delete account '" + target + "'? Quiz history is kept. (Y/N): ")) {
            return;
        }
        try {
            ctx.getService().deleteUser(this, target);
            System.out.println("Account deleted.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Sets a new password for any user. */
    private void resetPassword(AppContext ctx) {
        String target = ctx.getInput().readNonEmpty("Username: ");
        String password = ctx.getInput().readNonEmpty("New password (min 6 characters): ");
        try {
            ctx.getService().resetPassword(target, password);
            System.out.println("Password for " + target + " has been reset.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Moves a subject to another tutor. */
    private void reassignSubject(AppContext ctx) {
        Subject subject = ctx.chooseSubject();
        if (subject == null) {
            return;
        }
        String tutor = ctx.getInput().readNonEmpty("New tutor's username: ");
        try {
            ctx.getService().reassignSubject(subject.getCode(), tutor);
            System.out.println(subject.getCode() + " is now taught by " + tutor + ".");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Deletes a subject together with its questions. */
    private void deleteSubject(AppContext ctx) {
        Subject subject = ctx.chooseSubject();
        if (subject == null) {
            return;
        }
        int questions = ctx.getStore().countQuestions(subject.getCode());
        if (ctx.getInput().confirm("Delete " + subject + " and its " + questions + " question(s)? (Y/N): ")) {
            try {
                ctx.getService().deleteSubject(subject.getCode());
                System.out.println("Subject deleted.");
            } catch (StudyBuddyException e) {
                AppContext.printError(e);
            }
        }
    }
}
