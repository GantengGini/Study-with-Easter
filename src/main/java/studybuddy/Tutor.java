package studybuddy;

/**
 * A tutor account. Tutors own subjects, build question banks (manually or
 * with AI help) and view their students' results.
 * Business rule: a tutor can only change questions in subjects they own.
 */
public class Tutor extends User {

    private String department;

    /**
     * @param username     login name
     * @param passwordHash hashed password
     * @param fullName     display name
     * @param department   tutor's department
     */
    public Tutor(String username, String passwordHash, String fullName, String department) {
        super(username, passwordHash, fullName);
        this.department = department;
    }

    @Override
    public String getRole() {
        return "TUTOR";
    }

    @Override
    protected String getExtraField() {
        return department;
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public String getProfileSummary() {
        return super.getProfileSummary() + " Department: " + department;
    }

    @Override
    public String[] getFeatureList() {
        return new String[]{"My Subjects", "Question Bank", "Add Question", "AI Question Generator",
            "Student Essays", "Class Report", "Account"};
    }

    /**
     * Tutor text menu loop (console version).
     */
    @Override
    public void showMenu(AppContext ctx) {
        InputHelper in = ctx.getInput();
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println();
            System.out.println("========== TUTOR MENU (" + fullName + ") ==========");
            System.out.println("1. View my subjects");
            System.out.println("2. Add a new subject");
            System.out.println("3. Add a question manually");
            System.out.println("4. Generate questions with AI          [AI]");
            System.out.println("5. View questions of a subject");
            System.out.println("6. Search questions by keyword");
            System.out.println("7. Delete a question");
            System.out.println("8. Class results report (saved to file)");
            System.out.println("9. Change password");
            System.out.println("0. Logout");
            int choice = in.readInt("Enter choice: ", 0, 9);
            switch (choice) {
                case 1:
                    ctx.printSubjects(ctx.getStore().getSubjectsByTutor(username));
                    break;
                case 2:
                    addSubject(ctx);
                    break;
                case 3:
                    addQuestionManually(ctx);
                    break;
                case 4:
                    generateQuestionsWithAI(ctx);
                    break;
                case 5:
                    viewQuestions(ctx);
                    break;
                case 6:
                    searchQuestions(ctx);
                    break;
                case 7:
                    deleteQuestion(ctx);
                    break;
                case 8:
                    String report = ReportGenerator.buildClassReport(ctx.getStore(), this);
                    System.out.println(report);
                    System.out.println("Report saved to " + ReportGenerator.saveReport("class_" + username, report));
                    break;
                case 9:
                    changePassword(ctx);
                    break;
                default:
                    loggedIn = false;
                    System.out.println("Logged out. Goodbye, " + fullName + "!");
            }
            if (loggedIn) {
                in.pause();
            }
        }
    }

    /** Lets the tutor pick one of their own subjects. */
    private Subject chooseMySubject(AppContext ctx) {
        Subject[] mine = ctx.getStore().getSubjectsByTutor(username);
        if (mine.length == 0) {
            System.out.println("You do not own any subjects yet. Add one first (option 2).");
            return null;
        }
        return ctx.chooseSubject(mine);
    }

    /** Asks the tutor to choose EASY, MEDIUM or HARD. */
    private String chooseDifficulty(InputHelper in) {
        System.out.println("Difficulty: 1. EASY  2. MEDIUM  3. HARD");
        return StudyService.DIFFICULTIES[in.readInt("Choose difficulty: ", 1, 3) - 1];
    }

    /** Creates a new subject owned by this tutor. */
    private void addSubject(AppContext ctx) {
        InputHelper in = ctx.getInput();
        String code = in.readNonEmpty("Subject code (e.g. PHY101): ");
        String name = in.readNonEmpty("Subject name: ");
        String description = in.readNonEmpty("Short description (topics covered): ");
        try {
            Subject s = ctx.getService().addSubject(this, code, name, description);
            System.out.println("Subject " + s.getCode() + " added.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Adds one question typed in by the tutor. */
    private void addQuestionManually(AppContext ctx) {
        Subject subject = chooseMySubject(ctx);
        if (subject == null) {
            return;
        }
        InputHelper in = ctx.getInput();
        String text = in.readNonEmpty("Question text: ");
        String a = in.readNonEmpty("Option A: ");
        String b = in.readNonEmpty("Option B: ");
        String c = in.readNonEmpty("Option C: ");
        String d = in.readNonEmpty("Option D: ");
        char answer = in.readLetter("Correct answer (A-D): ", Question.LETTERS);
        String difficulty = chooseDifficulty(in);
        try {
            Question q = ctx.getService().addQuestion(this, subject.getCode(), text, a, b, c, d, answer, difficulty, "MANUAL");
            System.out.println("Question " + q.getId() + " added to " + subject.getCode() + ".");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** AI feature: the AI drafts questions and the tutor accepts or rejects each one. */
    private void generateQuestionsWithAI(AppContext ctx) {
        Subject subject = chooseMySubject(ctx);
        if (subject == null) {
            return;
        }
        InputHelper in = ctx.getInput();
        String topic = in.readNonEmpty("Topic (e.g. 'for loops'): ");
        int count = in.readInt("How many questions (1-5)? ", 1, 5);
        String difficulty = chooseDifficulty(in);
        System.out.println("Asking the AI to draft questions, please wait...");
        try {
            Question[] drafts = ctx.getService().generateQuestionsAI(this, subject.getCode(), topic, count, difficulty);
            int added = 0;
            for (int i = 0; i < drafts.length; i++) {
                drafts[i].display();
                if (in.confirm("Add this question to the bank? (Y/N): ")) {
                    ctx.getService().addDraftQuestion(this, drafts[i]);
                    added++;
                }
            }
            System.out.println(added + " AI-generated question(s) added to " + subject.getCode() + ".");
        } catch (AIServiceException e) {
            AppContext.printAIFallback(e);
            System.out.println("You can still add questions yourself with option 3 (Add a question manually).");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /** Lists every question in one of the tutor's subjects. */
    private void viewQuestions(AppContext ctx) {
        Subject subject = chooseMySubject(ctx);
        if (subject == null) {
            return;
        }
        Question[] list = ctx.getStore().getQuestionsBySubject(subject.getCode());
        for (int i = 0; i < list.length; i++) {
            list[i].display();
        }
        System.out.println("\nTotal: " + list.length + " question(s).");
    }

    /** Searches all questions by keyword. */
    private void searchQuestions(AppContext ctx) {
        String keyword = ctx.getInput().readNonEmpty("Keyword: ");
        Question[] results = ctx.getStore().searchQuestions(keyword);
        for (int i = 0; i < results.length; i++) {
            results[i].display();
        }
        System.out.println("\nFound " + results.length + " question(s).");
    }

    /** Deletes a question, but only from the tutor's own subjects. */
    private void deleteQuestion(AppContext ctx) {
        String id = ctx.getInput().readNonEmpty("Question ID to delete (e.g. Q003): ");
        Question q = ctx.getStore().findQuestion(id);
        if (q != null) {
            q.display();
            if (!ctx.getInput().confirm("Delete this question? (Y/N): ")) {
                return;
            }
        }
        try {
            ctx.getService().deleteQuestion(this, id);
            System.out.println("Question deleted.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }
}
