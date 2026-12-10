package studybuddy;

/**
 * A student account. Students take quizzes, track their progress, ask the
 * AI tutor questions and create study plans.
 */
public class Student extends User {

    private String programme;

    /**
     * @param username     login name
     * @param passwordHash hashed password
     * @param fullName     display name
     * @param programme    study programme, e.g. "Computer Science"
     */
    public Student(String username, String passwordHash, String fullName, String programme) {
        super(username, passwordHash, fullName);
        this.programme = programme;
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    protected String getExtraField() {
        return programme;
    }

    public String getProgramme() {
        return programme;
    }

    @Override
    public String getProfileSummary() {
        return super.getProfileSummary() + " Programme: " + programme;
    }

    @Override
    public String[] getFeatureList() {
        return new String[]{"Dashboard", "Take a Quiz", "Review Mistakes", "Quiz History", "Study Methods",
            "Essay Practice", "AI Tutor", "Study Planner", "Reports", "Account"};
    }

    /**
     * Student text menu loop (console version).
     */
    @Override
    public void showMenu(AppContext ctx) {
        InputHelper in = ctx.getInput();
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println();
            System.out.println("========== STUDENT MENU (" + fullName + ") ==========");
            System.out.println("1. View subjects");
            System.out.println("2. Take a quiz");
            System.out.println("3. View my quiz history");
            System.out.println("4. Ask the AI tutor a question        [AI]");
            System.out.println("5. Create a personalised study plan   [AI]");
            System.out.println("6. View my saved study plans");
            System.out.println("7. Generate my progress report (saved to file)");
            System.out.println("8. View leaderboard");
            System.out.println("9. Change password");
            System.out.println("0. Logout");
            int choice = in.readInt("Enter choice: ", 0, 9);
            switch (choice) {
                case 1:
                    ctx.printSubjects();
                    break;
                case 2:
                    takeQuiz(ctx);
                    break;
                case 3:
                    viewHistory(ctx);
                    break;
                case 4:
                    askTutor(ctx);
                    break;
                case 5:
                    createStudyPlan(ctx);
                    break;
                case 6:
                    viewPlans(ctx);
                    break;
                case 7:
                    String report = ReportGenerator.buildStudentReport(ctx.getStore(), this);
                    System.out.println(report);
                    System.out.println("Report saved to " + ReportGenerator.saveReport("progress_" + username, report));
                    break;
                case 8:
                    System.out.println(ReportGenerator.buildLeaderboard(ctx.getStore()));
                    break;
                case 9:
                    changePassword(ctx);
                    break;
                default:
                    loggedIn = false;
                    System.out.println("Logged out. See you next time, " + fullName + "!");
            }
            if (loggedIn) {
                in.pause();
            }
        }
    }

    /** Lets the student choose a subject and take a quiz. */
    private void takeQuiz(AppContext ctx) {
        Subject subject = ctx.chooseSubject();
        if (subject == null) {
            return;
        }
        int available = ctx.getStore().countQuestions(subject.getCode());
        if (available == 0) {
            System.out.println("This subject has no questions yet. Please ask your tutor to add some.");
            return;
        }
        int max = Math.min(available, 10);
        int n = ctx.getInput().readInt("How many questions (1-" + max + ")? ", 1, max);
        QuizEngine.runQuiz(ctx, this, subject, n);
    }

    /** Shows every quiz this student has taken. */
    private void viewHistory(AppContext ctx) {
        QuizAttempt[] list = ctx.getStore().getAttemptsByUser(username);
        if (list.length == 0) {
            System.out.println("You have not taken any quizzes yet.");
            return;
        }
        System.out.printf("%-6s %-17s %-9s %-7s %s%n", "ID", "Date", "Subject", "Score", "Percent");
        for (int i = 0; i < list.length; i++) {
            QuizAttempt a = list[i];
            System.out.printf("%-6s %-17s %-9s %-7s %5.1f%%%n", a.getId(), a.getDateTime(), a.getSubjectCode(),
                    a.getScore() + "/" + a.getTotal(), a.getPercentage());
        }
        System.out.printf("Overall average: %.1f%%%n", ctx.getStore().getAveragePercent(username, null));
    }

    /** AI feature: free-form question to the AI tutor, with offline fallback. */
    private void askTutor(AppContext ctx) {
        System.out.println("Pick a subject for context (or 0 for a general question):");
        Subject subject = ctx.chooseSubject();
        String question = ctx.getInput().readNonEmpty("Type your question: ");
        System.out.println("Asking the AI tutor, please wait...");
        try {
            AppContext.printAIBox("AI Tutor", ctx.getService().askTutor(subject, question));
        } catch (AIServiceException e) {
            AppContext.printAIFallback(e);
            System.out.println(ctx.getService().offlineTutorHelp(subject, question));
        } catch (InvalidInputException e) {
            AppContext.printError(e);
        }
    }

    /** AI feature: personalised study plan, with offline fallback. */
    private void createStudyPlan(AppContext ctx) {
        InputHelper in = ctx.getInput();
        StudyService service = ctx.getService();
        int days = in.readInt("How many days until your exam (1-30)? ", 1, 30);
        int hours = in.readInt("How many hours can you study per day (1-12)? ", 1, 12);
        String goal = in.readLine("Your goal (optional, e.g. 'score an A in Java'): ");

        String planText;
        String source = "AI";
        System.out.println("Creating your study plan, please wait...");
        try {
            try {
                planText = service.studyPlanAI(this, days, hours, goal);
            } catch (AIServiceException e) {
                AppContext.printAIFallback(e);
                planText = service.studyPlanOffline(this, days, hours);
                source = "OFFLINE";
            }
            AppContext.printAIBox("Your study plan (" + source + ")", planText);
            if (in.confirm("Save this study plan? (Y/N): ")) {
                service.savePlan(this, days, source, planText);
                System.out.println("Study plan saved.");
            }
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Shows the study plans this student has saved. */
    private void viewPlans(AppContext ctx) {
        StudyPlan[] list = ctx.getStore().getPlansByUser(username);
        if (list.length == 0) {
            System.out.println("You have no saved study plans.");
            return;
        }
        for (int i = 0; i < list.length; i++) {
            System.out.println((i + 1) + ". " + list[i].getCreatedAt() + " (" + list[i].getSource() + ", "
                    + list[i].getDays() + " days)");
        }
        int choice = ctx.getInput().readInt("Open which plan (0 to go back)? ", 0, list.length);
        if (choice > 0) {
            AppContext.printAIBox("Study plan from " + list[choice - 1].getCreatedAt(), list[choice - 1].getPlanText());
        }
    }
}
