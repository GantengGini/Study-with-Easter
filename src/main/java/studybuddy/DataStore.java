package studybuddy;

/**
 * Holds all application data in plain Java arrays, each with its own int
 * counter (no ArrayList/HashMap). Provides add, search and delete operations
 * using loops, and loads/saves every array to a .txt file in the data folder.
 */
public class DataStore {

    public static final String USERS_FILE = FileManager.DATA_DIR + "/users.txt";
    public static final String SUBJECTS_FILE = FileManager.DATA_DIR + "/subjects.txt";
    public static final String QUESTIONS_FILE = FileManager.DATA_DIR + "/questions.txt";
    public static final String ATTEMPTS_FILE = FileManager.DATA_DIR + "/attempts.txt";
    public static final String PLANS_FILE = FileManager.DATA_DIR + "/studyplans.txt";
    public static final String ESSAYS_FILE = FileManager.DATA_DIR + "/essays.txt";
    public static final String ESSAY_SUBMISSIONS_FILE = FileManager.DATA_DIR + "/essay_submissions.txt";
    public static final String SESSIONS_FILE = FileManager.DATA_DIR + "/study_sessions.txt";
    public static final String REVIEW_FILE = FileManager.DATA_DIR + "/review_cards.txt";
    public static final String COUNTDOWNS_FILE = FileManager.DATA_DIR + "/countdowns.txt";
    public static final String GOALS_FILE = FileManager.DATA_DIR + "/goals.txt";

    public static final int MAX_USERS = 200;
    public static final int MAX_SUBJECTS = 50;
    public static final int MAX_QUESTIONS = 3000;
    public static final int MAX_ATTEMPTS = 2000;
    public static final int MAX_PLANS = 500;

    private final User[] users = new User[MAX_USERS];
    private int userCount = 0;

    private final Subject[] subjects = new Subject[MAX_SUBJECTS];
    private int subjectCount = 0;

    private final Question[] questions = new Question[MAX_QUESTIONS];
    private int questionCount = 0;

    private final QuizAttempt[] attempts = new QuizAttempt[MAX_ATTEMPTS];
    private int attemptCount = 0;

    private final StudyPlan[] plans = new StudyPlan[MAX_PLANS];
    private int planCount = 0;

    public static final int MAX_ESSAY_PROMPTS = 500;
    public static final int MAX_ESSAY_SUBMISSIONS = 2000;

    private final EssayPrompt[] essayPrompts = new EssayPrompt[MAX_ESSAY_PROMPTS];
    private int essayPromptCount = 0;

    private final EssaySubmission[] essaySubmissions = new EssaySubmission[MAX_ESSAY_SUBMISSIONS];
    private int essaySubmissionCount = 0;

    public static final int MAX_SESSIONS = 5000;
    public static final int MAX_REVIEW_CARDS = 5000;
    public static final int MAX_COUNTDOWNS = 500;

    private final StudySession[] sessions = new StudySession[MAX_SESSIONS];
    private int sessionCount = 0;

    private final ReviewCard[] reviewCards = new ReviewCard[MAX_REVIEW_CARDS];
    private int reviewCardCount = 0;

    private final Countdown[] countdowns = new Countdown[MAX_COUNTDOWNS];
    private int countdownCount = 0;

    // Daily study goal per student, kept in two parallel arrays.
    private final String[] goalUsers = new String[MAX_USERS];
    private final int[] goalMinutes = new int[MAX_USERS];
    private int goalCount = 0;

    // ------------------------------------------------------------------
    // Loading and saving
    // ------------------------------------------------------------------

    /**
     * Loads every data file. On the very first run (no users yet) it creates
     * sample accounts, subjects and questions so the app can be tried at once.
     */
    public void loadAll() {
        FileManager.ensureDirectory(FileManager.DATA_DIR);
        FileManager.ensureDirectory(FileManager.REPORT_DIR);

        String[] lines = FileManager.readLines(USERS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                User u = User.fromFileString(lines[i]);
                if (userCount < MAX_USERS) {
                    users[userCount++] = u;
                }
            } catch (InvalidInputException e) {
                warnBadLine(USERS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(SUBJECTS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                Subject s = Subject.fromFileString(lines[i]);
                if (subjectCount < MAX_SUBJECTS) {
                    subjects[subjectCount++] = s;
                }
            } catch (InvalidInputException e) {
                warnBadLine(SUBJECTS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(QUESTIONS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                Question q = Question.fromFileString(lines[i]);
                if (questionCount < MAX_QUESTIONS) {
                    questions[questionCount++] = q;
                }
            } catch (InvalidInputException e) {
                warnBadLine(QUESTIONS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(ATTEMPTS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                QuizAttempt a = QuizAttempt.fromFileString(lines[i]);
                if (attemptCount < MAX_ATTEMPTS) {
                    attempts[attemptCount++] = a;
                }
            } catch (InvalidInputException e) {
                warnBadLine(ATTEMPTS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(PLANS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                StudyPlan p = StudyPlan.fromFileString(lines[i]);
                if (planCount < MAX_PLANS) {
                    plans[planCount++] = p;
                }
            } catch (InvalidInputException e) {
                warnBadLine(PLANS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(ESSAYS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                EssayPrompt e = EssayPrompt.fromFileString(lines[i]);
                if (essayPromptCount < MAX_ESSAY_PROMPTS) {
                    essayPrompts[essayPromptCount++] = e;
                }
            } catch (InvalidInputException e) {
                warnBadLine(ESSAYS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(ESSAY_SUBMISSIONS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                EssaySubmission e = EssaySubmission.fromFileString(lines[i]);
                if (essaySubmissionCount < MAX_ESSAY_SUBMISSIONS) {
                    essaySubmissions[essaySubmissionCount++] = e;
                }
            } catch (InvalidInputException e) {
                warnBadLine(ESSAY_SUBMISSIONS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(SESSIONS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                StudySession s = StudySession.fromFileString(lines[i]);
                if (sessionCount < MAX_SESSIONS) {
                    sessions[sessionCount++] = s;
                }
            } catch (InvalidInputException e) {
                warnBadLine(SESSIONS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(REVIEW_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                ReviewCard c = ReviewCard.fromFileString(lines[i]);
                if (reviewCardCount < MAX_REVIEW_CARDS) {
                    reviewCards[reviewCardCount++] = c;
                }
            } catch (InvalidInputException e) {
                warnBadLine(REVIEW_FILE, i, e);
            }
        }

        lines = FileManager.readLines(COUNTDOWNS_FILE);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                Countdown c = Countdown.fromFileString(lines[i]);
                if (countdownCount < MAX_COUNTDOWNS) {
                    countdowns[countdownCount++] = c;
                }
            } catch (InvalidInputException e) {
                warnBadLine(COUNTDOWNS_FILE, i, e);
            }
        }

        lines = FileManager.readLines(GOALS_FILE);
        for (int i = 0; i < lines.length; i++) {
            String[] p = lines[i].split("\\|", -1);
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                if (p.length < 2) {
                    throw new InvalidInputException("expected username|minutes");
                }
                int minutes = InputHelper.parseIntInRange(p[1], 1, 1440);
                if (goalCount < MAX_USERS) {
                    goalUsers[goalCount] = p[0];
                    goalMinutes[goalCount] = minutes;
                    goalCount++;
                }
            } catch (InvalidInputException e) {
                warnBadLine(GOALS_FILE, i, e);
            }
        }

        if (userCount == 0) {
            seedSampleData();
            saveAll();
            System.out.println("First run detected: sample accounts, subjects and questions were created.");
        }
    }

    /** Prints a warning for a line that could not be read, then carries on. */
    private void warnBadLine(String file, int index, InvalidInputException e) {
        System.out.println("Warning: skipped line " + (index + 1) + " of " + file + " (" + e.getMessage() + ")");
    }

    /** Saves every array to its text file. */
    public void saveAll() {
        saveUsers();
        saveSubjects();
        saveQuestions();
        saveAttempts();
        savePlans();
        saveEssayPrompts();
        saveEssaySubmissions();
        saveSessions();
        saveReviewCards();
        saveCountdowns();
        saveGoals();
    }

    public void saveUsers() {
        String[] lines = new String[userCount];
        for (int i = 0; i < userCount; i++) {
            lines[i] = users[i].toFileString();
        }
        FileManager.writeLines(USERS_FILE, lines, userCount);
    }

    public void saveSubjects() {
        String[] lines = new String[subjectCount];
        for (int i = 0; i < subjectCount; i++) {
            lines[i] = subjects[i].toFileString();
        }
        FileManager.writeLines(SUBJECTS_FILE, lines, subjectCount);
    }

    public void saveQuestions() {
        String[] lines = new String[questionCount];
        for (int i = 0; i < questionCount; i++) {
            lines[i] = questions[i].toFileString();
        }
        FileManager.writeLines(QUESTIONS_FILE, lines, questionCount);
    }

    public void saveAttempts() {
        String[] lines = new String[attemptCount];
        for (int i = 0; i < attemptCount; i++) {
            lines[i] = attempts[i].toFileString();
        }
        FileManager.writeLines(ATTEMPTS_FILE, lines, attemptCount);
    }

    public void savePlans() {
        String[] lines = new String[planCount];
        for (int i = 0; i < planCount; i++) {
            lines[i] = plans[i].toFileString();
        }
        FileManager.writeLines(PLANS_FILE, lines, planCount);
    }

    // ------------------------------------------------------------------
    // Users
    // ------------------------------------------------------------------

    public int getUserCount() {
        return userCount;
    }

    public User getUser(int index) {
        return users[index];
    }

    /**
     * Linear search for a user by username (case-insensitive).
     *
     * @param username username to find
     * @return the user, or null if not found
     */
    public User findUser(String username) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(username)) {
                return users[i];
            }
        }
        return null;
    }

    /**
     * Adds a user and saves users.txt.
     *
     * @throws StorageFullException if the users array is full
     */
    public void addUser(User user) throws StorageFullException {
        if (userCount >= MAX_USERS) {
            throw new StorageFullException("the user list is full (maximum " + MAX_USERS + ").");
        }
        users[userCount++] = user;
        saveUsers();
    }

    /**
     * Deletes a user by shifting the remaining elements left.
     *
     * @return true if the user was found and deleted
     */
    public boolean deleteUser(String username) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < userCount - 1; j++) {
                    users[j] = users[j + 1];
                }
                users[--userCount] = null;
                saveUsers();
                return true;
            }
        }
        return false;
    }

    /**
     * @param role "STUDENT", "TUTOR" or "ADMIN"
     * @return how many users have that role
     */
    public int countUsersByRole(String role) {
        int count = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getRole().equals(role)) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------
    // Subjects
    // ------------------------------------------------------------------

    public int getSubjectCount() {
        return subjectCount;
    }

    public Subject getSubject(int index) {
        return subjects[index];
    }

    /** @return a copy of all subjects in an exact-size array */
    public Subject[] getAllSubjects() {
        Subject[] result = new Subject[subjectCount];
        for (int i = 0; i < subjectCount; i++) {
            result[i] = subjects[i];
        }
        return result;
    }

    /**
     * @param tutorUsername tutor's username
     * @return the subjects owned by that tutor
     */
    public Subject[] getSubjectsByTutor(String tutorUsername) {
        int count = 0;
        for (int i = 0; i < subjectCount; i++) {
            if (subjects[i].getTutorUsername().equalsIgnoreCase(tutorUsername)) {
                count++;
            }
        }
        Subject[] result = new Subject[count];
        int k = 0;
        for (int i = 0; i < subjectCount; i++) {
            if (subjects[i].getTutorUsername().equalsIgnoreCase(tutorUsername)) {
                result[k++] = subjects[i];
            }
        }
        return result;
    }

    /** @return the subject with that code, or null */
    public Subject findSubject(String code) {
        for (int i = 0; i < subjectCount; i++) {
            if (subjects[i].getCode().equalsIgnoreCase(code)) {
                return subjects[i];
            }
        }
        return null;
    }

    /** Adds a record and saves it to file. @throws StorageFullException if the array is full */
    public void addSubject(Subject subject) throws StorageFullException {
        if (subjectCount >= MAX_SUBJECTS) {
            throw new StorageFullException("the subject list is full (maximum " + MAX_SUBJECTS + ").");
        }
        subjects[subjectCount++] = subject;
        saveSubjects();
    }

    /**
     * Deletes a subject and every question that belongs to it.
     *
     * @return true if the subject was found
     */
    public boolean deleteSubject(String code) {
        int index = -1;
        for (int i = 0; i < subjectCount; i++) {
            if (subjects[i].getCode().equalsIgnoreCase(code)) {
                index = i;
                break;
            }
        }
        if (index == -1) {
            return false;
        }
        for (int j = index; j < subjectCount - 1; j++) {
            subjects[j] = subjects[j + 1];
        }
        subjects[--subjectCount] = null;

        // Remove the subject's questions (loop backwards so shifting is safe).
        for (int i = questionCount - 1; i >= 0; i--) {
            if (questions[i].getSubjectCode().equalsIgnoreCase(code)) {
                for (int j = i; j < questionCount - 1; j++) {
                    questions[j] = questions[j + 1];
                }
                questions[--questionCount] = null;
            }
        }
        saveSubjects();
        saveQuestions();
        return true;
    }

    // ------------------------------------------------------------------
    // Questions
    // ------------------------------------------------------------------

    public int getQuestionCount() {
        return questionCount;
    }

    public Question getQuestion(int index) {
        return questions[index];
    }

    /** @return the question with that ID, or null */
    public Question findQuestion(String id) {
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getId().equalsIgnoreCase(id)) {
                return questions[i];
            }
        }
        return null;
    }

    /** @return all questions of one subject in an exact-size array */
    public Question[] getQuestionsBySubject(String subjectCode) {
        int count = countQuestions(subjectCode);
        Question[] result = new Question[count];
        int k = 0;
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getSubjectCode().equalsIgnoreCase(subjectCode)) {
                result[k++] = questions[i];
            }
        }
        return result;
    }

    /** @return number of questions in a subject */
    public int countQuestions(String subjectCode) {
        int count = 0;
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getSubjectCode().equalsIgnoreCase(subjectCode)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Searches question text for a keyword (case-insensitive).
     *
     * @param keyword word to look for
     * @return matching questions
     */
    public Question[] searchQuestions(String keyword) {
        String key = keyword.toLowerCase();
        int count = 0;
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getText().toLowerCase().contains(key)) {
                count++;
            }
        }
        Question[] result = new Question[count];
        int k = 0;
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getText().toLowerCase().contains(key)) {
                result[k++] = questions[i];
            }
        }
        return result;
    }

    /** @return next free question ID such as "Q013" */
    public String nextQuestionId() {
        int max = 0;
        for (int i = 0; i < questionCount; i++) {
            try {
                int n = Integer.parseInt(questions[i].getId().substring(1));
                if (n > max) {
                    max = n;
                }
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                // Ignore IDs that do not follow the Q### pattern.
            }
        }
        return String.format("Q%03d", max + 1);
    }

    /** Adds a record and saves it to file. @throws StorageFullException if the array is full */
    public void addQuestion(Question question) throws StorageFullException {
        if (questionCount >= MAX_QUESTIONS) {
            throw new StorageFullException("the question bank is full (maximum " + MAX_QUESTIONS + ").");
        }
        questions[questionCount++] = question;
        saveQuestions();
    }

    /** Deletes a question by ID. @return true if found */
    public boolean deleteQuestion(String id) {
        for (int i = 0; i < questionCount; i++) {
            if (questions[i].getId().equalsIgnoreCase(id)) {
                for (int j = i; j < questionCount - 1; j++) {
                    questions[j] = questions[j + 1];
                }
                questions[--questionCount] = null;
                saveQuestions();
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Quiz attempts
    // ------------------------------------------------------------------

    public int getAttemptCount() {
        return attemptCount;
    }

    public QuizAttempt getAttempt(int index) {
        return attempts[index];
    }

    /** @return next free attempt ID such as "A0007" */
    public String nextAttemptId() {
        return String.format("A%04d", attemptCount + 1);
    }

    /** Adds a record and saves it to file. @throws StorageFullException if the array is full */
    public void addAttempt(QuizAttempt attempt) throws StorageFullException {
        if (attemptCount >= MAX_ATTEMPTS) {
            throw new StorageFullException("the quiz attempt list is full (maximum " + MAX_ATTEMPTS + ").");
        }
        attempts[attemptCount++] = attempt;
        saveAttempts();
    }

    /** @return all attempts made by one student */
    public QuizAttempt[] getAttemptsByUser(String username) {
        int count = 0;
        for (int i = 0; i < attemptCount; i++) {
            if (attempts[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        QuizAttempt[] result = new QuizAttempt[count];
        int k = 0;
        for (int i = 0; i < attemptCount; i++) {
            if (attempts[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = attempts[i];
            }
        }
        return result;
    }

    /**
     * Counts a student's attempts in one subject.
     *
     * @param username    student username
     * @param subjectCode subject code, or null for all subjects
     */
    public int countAttempts(String username, String subjectCode) {
        int count = 0;
        for (int i = 0; i < attemptCount; i++) {
            QuizAttempt a = attempts[i];
            if (a.getUsername().equalsIgnoreCase(username)
                    && (subjectCode == null || a.getSubjectCode().equalsIgnoreCase(subjectCode))) {
                count++;
            }
        }
        return count;
    }

    /**
     * Average percentage of a student's attempts.
     *
     * @param username    student username
     * @param subjectCode subject code, or null for all subjects
     * @return average from 0 to 100, or -1 if there are no attempts
     */
    public double getAveragePercent(String username, String subjectCode) {
        double total = 0;
        int count = 0;
        for (int i = 0; i < attemptCount; i++) {
            QuizAttempt a = attempts[i];
            if (a.getUsername().equalsIgnoreCase(username)
                    && (subjectCode == null || a.getSubjectCode().equalsIgnoreCase(subjectCode))) {
                total += a.getPercentage();
                count++;
            }
        }
        if (count == 0) {
            return -1;
        }
        return total / count;
    }

    // ------------------------------------------------------------------
    // Study plans
    // ------------------------------------------------------------------

    public int getPlanCount() {
        return planCount;
    }

    /** Adds a record and saves it to file. @throws StorageFullException if the array is full */
    public void addPlan(StudyPlan plan) throws StorageFullException {
        if (planCount >= MAX_PLANS) {
            throw new StorageFullException("the study plan list is full (maximum " + MAX_PLANS + ").");
        }
        plans[planCount++] = plan;
        savePlans();
    }

    /** @return all study plans saved by one student */
    public StudyPlan[] getPlansByUser(String username) {
        int count = 0;
        for (int i = 0; i < planCount; i++) {
            if (plans[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        StudyPlan[] result = new StudyPlan[count];
        int k = 0;
        for (int i = 0; i < planCount; i++) {
            if (plans[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = plans[i];
            }
        }
        return result;
    }


    // ------------------------------------------------------------------
    // Essay questions and essay submissions
    // ------------------------------------------------------------------

    public void saveEssayPrompts() {
        String[] lines = new String[essayPromptCount];
        for (int i = 0; i < essayPromptCount; i++) {
            lines[i] = essayPrompts[i].toFileString();
        }
        FileManager.writeLines(ESSAYS_FILE, lines, essayPromptCount);
    }

    public void saveEssaySubmissions() {
        String[] lines = new String[essaySubmissionCount];
        for (int i = 0; i < essaySubmissionCount; i++) {
            lines[i] = essaySubmissions[i].toFileString();
        }
        FileManager.writeLines(ESSAY_SUBMISSIONS_FILE, lines, essaySubmissionCount);
    }

    /** @return next free essay question ID such as "E049" (one more than the largest ID in use) */
    public String nextEssayPromptId() {
        int max = 0;
        for (int i = 0; i < essayPromptCount; i++) {
            String id = essayPrompts[i].getId();
            try {
                max = Math.max(max, Integer.parseInt(id.substring(1)));
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                // ignore IDs that do not follow the E### pattern
            }
        }
        return String.format("E%03d", max + 1);
    }

    /** Adds an essay question and saves it. @throws StorageFullException if the array is full */
    public void addEssayPrompt(EssayPrompt prompt) throws StorageFullException {
        if (essayPromptCount >= MAX_ESSAY_PROMPTS) {
            throw new StorageFullException("the essay question list is full (maximum " + MAX_ESSAY_PROMPTS + ").");
        }
        essayPrompts[essayPromptCount++] = prompt;
        saveEssayPrompts();
    }

    /** Linear search for an essay question by ID. @return the question, or null */
    public EssayPrompt findEssayPrompt(String id) {
        for (int i = 0; i < essayPromptCount; i++) {
            if (essayPrompts[i].getId().equalsIgnoreCase(id)) {
                return essayPrompts[i];
            }
        }
        return null;
    }

    /** @return the essay questions of one subject */
    public EssayPrompt[] getEssayPromptsBySubject(String subjectCode) {
        int count = 0;
        for (int i = 0; i < essayPromptCount; i++) {
            if (essayPrompts[i].getSubjectCode().equalsIgnoreCase(subjectCode)) {
                count++;
            }
        }
        EssayPrompt[] result = new EssayPrompt[count];
        int k = 0;
        for (int i = 0; i < essayPromptCount; i++) {
            if (essayPrompts[i].getSubjectCode().equalsIgnoreCase(subjectCode)) {
                result[k++] = essayPrompts[i];
            }
        }
        return result;
    }

    /** @return next free essay submission ID such as "S0004" */
    public String nextEssaySubmissionId() {
        return String.format("S%04d", essaySubmissionCount + 1);
    }

    /** Adds an essay submission and saves it. @throws StorageFullException if the array is full */
    public void addEssaySubmission(EssaySubmission submission) throws StorageFullException {
        if (essaySubmissionCount >= MAX_ESSAY_SUBMISSIONS) {
            throw new StorageFullException("the essay list is full (maximum " + MAX_ESSAY_SUBMISSIONS + ").");
        }
        essaySubmissions[essaySubmissionCount++] = submission;
        saveEssaySubmissions();
    }

    /** @return all essays written by one student */
    public EssaySubmission[] getEssaySubmissionsByUser(String username) {
        int count = 0;
        for (int i = 0; i < essaySubmissionCount; i++) {
            if (essaySubmissions[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        EssaySubmission[] result = new EssaySubmission[count];
        int k = 0;
        for (int i = 0; i < essaySubmissionCount; i++) {
            if (essaySubmissions[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = essaySubmissions[i];
            }
        }
        return result;
    }

    /** Linear search for an essay submission by ID. @return the submission, or null */
    public EssaySubmission findEssaySubmission(String id) {
        for (int i = 0; i < essaySubmissionCount; i++) {
            if (essaySubmissions[i].getId().equalsIgnoreCase(id)) {
                return essaySubmissions[i];
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Study sessions (focus timer)
    // ------------------------------------------------------------------

    public void saveSessions() {
        String[] lines = new String[sessionCount];
        for (int i = 0; i < sessionCount; i++) {
            lines[i] = sessions[i].toFileString();
        }
        FileManager.writeLines(SESSIONS_FILE, lines, sessionCount);
    }

    /** Adds a study session and saves it. @throws StorageFullException if the array is full */
    public void addSession(StudySession session) throws StorageFullException {
        if (sessionCount >= MAX_SESSIONS) {
            throw new StorageFullException("the study session list is full (maximum " + MAX_SESSIONS + ").");
        }
        sessions[sessionCount++] = session;
        saveSessions();
    }

    /** @return all study sessions of one student, oldest first */
    public StudySession[] getSessionsByUser(String username) {
        int count = 0;
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        StudySession[] result = new StudySession[count];
        int k = 0;
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = sessions[i];
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Review cards (spaced repetition of wrong answers)
    // ------------------------------------------------------------------

    public void saveReviewCards() {
        String[] lines = new String[reviewCardCount];
        for (int i = 0; i < reviewCardCount; i++) {
            lines[i] = reviewCards[i].toFileString();
        }
        FileManager.writeLines(REVIEW_FILE, lines, reviewCardCount);
    }

    /** @return the card for this student and question, or null */
    public ReviewCard findReviewCard(String username, String questionId) {
        for (int i = 0; i < reviewCardCount; i++) {
            if (reviewCards[i].getUsername().equalsIgnoreCase(username)
                    && reviewCards[i].getQuestionId().equalsIgnoreCase(questionId)) {
                return reviewCards[i];
            }
        }
        return null;
    }

    /** Adds a card (not saved yet: call saveReviewCards). @throws StorageFullException if full */
    public void addReviewCard(ReviewCard card) throws StorageFullException {
        if (reviewCardCount >= MAX_REVIEW_CARDS) {
            throw new StorageFullException("the review list is full (maximum " + MAX_REVIEW_CARDS + ").");
        }
        reviewCards[reviewCardCount++] = card;
    }

    /** @return all review cards of one student */
    public ReviewCard[] getReviewCardsByUser(String username) {
        int count = 0;
        for (int i = 0; i < reviewCardCount; i++) {
            if (reviewCards[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        ReviewCard[] result = new ReviewCard[count];
        int k = 0;
        for (int i = 0; i < reviewCardCount; i++) {
            if (reviewCards[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = reviewCards[i];
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Daily study goals
    // ------------------------------------------------------------------

    public void saveGoals() {
        String[] lines = new String[goalCount];
        for (int i = 0; i < goalCount; i++) {
            lines[i] = goalUsers[i] + "|" + goalMinutes[i];
        }
        FileManager.writeLines(GOALS_FILE, lines, goalCount);
    }

    /** @return the student's daily goal in minutes, or -1 if they have not set one */
    public int getGoalMinutes(String username) {
        for (int i = 0; i < goalCount; i++) {
            if (goalUsers[i].equalsIgnoreCase(username)) {
                return goalMinutes[i];
            }
        }
        return -1;
    }

    /** Sets (or changes) a student's daily goal and saves it. @throws StorageFullException if full */
    public void setGoalMinutes(String username, int minutes) throws StorageFullException {
        for (int i = 0; i < goalCount; i++) {
            if (goalUsers[i].equalsIgnoreCase(username)) {
                goalMinutes[i] = minutes;
                saveGoals();
                return;
            }
        }
        if (goalCount >= MAX_USERS) {
            throw new StorageFullException("the goal list is full (maximum " + MAX_USERS + ").");
        }
        goalUsers[goalCount] = username;
        goalMinutes[goalCount] = minutes;
        goalCount++;
        saveGoals();
    }

    // ------------------------------------------------------------------
    // Countdowns
    // ------------------------------------------------------------------

    public void saveCountdowns() {
        String[] lines = new String[countdownCount];
        for (int i = 0; i < countdownCount; i++) {
            lines[i] = countdowns[i].toFileString();
        }
        FileManager.writeLines(COUNTDOWNS_FILE, lines, countdownCount);
    }

    /** @return next free countdown ID such as "C007" (one more than the largest in use) */
    public String nextCountdownId() {
        int max = 0;
        for (int i = 0; i < countdownCount; i++) {
            try {
                max = Math.max(max, Integer.parseInt(countdowns[i].getId().substring(1)));
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                // ignore IDs that do not follow the C### pattern
            }
        }
        return String.format("C%03d", max + 1);
    }

    /** Adds a countdown and saves it. @throws StorageFullException if the array is full */
    public void addCountdown(Countdown countdown) throws StorageFullException {
        if (countdownCount >= MAX_COUNTDOWNS) {
            throw new StorageFullException("the countdown list is full (maximum " + MAX_COUNTDOWNS + ").");
        }
        countdowns[countdownCount++] = countdown;
        saveCountdowns();
    }

    /** @return all countdowns of one student, in the order they were added */
    public Countdown[] getCountdownsByUser(String username) {
        int count = 0;
        for (int i = 0; i < countdownCount; i++) {
            if (countdowns[i].getUsername().equalsIgnoreCase(username)) {
                count++;
            }
        }
        Countdown[] result = new Countdown[count];
        int k = 0;
        for (int i = 0; i < countdownCount; i++) {
            if (countdowns[i].getUsername().equalsIgnoreCase(username)) {
                result[k++] = countdowns[i];
            }
        }
        return result;
    }

    /**
     * Deletes one of a student's countdowns (shifts the array left).
     *
     * @return true if it was found and deleted
     */
    public boolean deleteCountdown(String username, String id) {
        for (int i = 0; i < countdownCount; i++) {
            if (countdowns[i].getId().equalsIgnoreCase(id) && countdowns[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < countdownCount - 1; j++) {
                    countdowns[j] = countdowns[j + 1];
                }
                countdowns[--countdownCount] = null;
                saveCountdowns();
                return true;
            }
        }
        return false;
    }

    /** @return the essay submissions for the given subject codes (for a tutor's view) */
    public EssaySubmission[] getEssaySubmissionsBySubjects(String[] subjectCodes, int codeCount) {
        int count = 0;
        for (int i = 0; i < essaySubmissionCount; i++) {
            if (inList(essaySubmissions[i].getSubjectCode(), subjectCodes, codeCount)) {
                count++;
            }
        }
        EssaySubmission[] result = new EssaySubmission[count];
        int k = 0;
        for (int i = 0; i < essaySubmissionCount; i++) {
            if (inList(essaySubmissions[i].getSubjectCode(), subjectCodes, codeCount)) {
                result[k++] = essaySubmissions[i];
            }
        }
        return result;
    }

    private static boolean inList(String value, String[] list, int count) {
        for (int i = 0; i < count; i++) {
            if (list[i].equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Sample data for the first run
    // ------------------------------------------------------------------

    /** Creates demo accounts, subjects and questions. */
    private void seedSampleData() {
        users[userCount++] = new Admin("admin", User.hashPassword("admin123"), "System Administrator");
        users[userCount++] = new Tutor("tutor1", User.hashPassword("tutor123"), "Dr. Aisha Rahman", "Computer Science");
        users[userCount++] = new Student("student1", User.hashPassword("student123"), "Ali Hassan", "Computer Science");
        users[userCount++] = new Student("student2", User.hashPassword("student123"), "Mei Ling Tan", "Software Engineering");

        subjects[subjectCount++] = new Subject("BM", "Bahasa Melayu",
                "Tatabahasa, peribahasa, simpulan bahasa dan penulisan karangan SPM", "tutor1");
        subjects[subjectCount++] = new Subject("BI", "English",
                "SPM English grammar, vocabulary, reported speech and writing", "tutor1");
        subjects[subjectCount++] = new Subject("SEJ", "Sejarah",
                "Sejarah Tingkatan 4 dan 5: kemerdekaan, pembentukan Malaysia dan Perlembagaan", "tutor1");
        subjects[subjectCount++] = new Subject("MATH", "Mathematics",
                "SPM Mathematics: algebra, number bases, statistics, probability and graphs", "tutor1");
        subjects[subjectCount++] = new Subject("MORAL", "Pendidikan Moral",
                "Nilai murni, tanggungjawab, perpaduan dan Rukun Negara", "tutor1");
        subjects[subjectCount++] = new Subject("ADDMATH", "Additional Mathematics",
                "Functions, quadratics, indices and logarithms, progressions, calculus", "tutor1");
        subjects[subjectCount++] = new Subject("PHY", "Physics",
                "Forces and motion, pressure, heat, waves, electricity and radioactivity", "tutor1");
        subjects[subjectCount++] = new Subject("CHEM", "Chemistry",
                "Atomic structure, Periodic Table, chemical bonds, mole concept, acids and redox", "tutor1");
        subjects[subjectCount++] = new Subject("BIO", "Biology",
                "Cell biology, nutrition, transport, coordination and inheritance", "tutor1");

        addSeed("BM", "Peribahasa 'bagai aur dengan tebing' bermaksud...",
                "saling membantu", "saling bermusuhan", "sombong dan bongkak", "malas bekerja", 'A', "EASY");
        addSeed("BM", "Pilih sinonim bagi perkataan 'cerdik'.",
                "bodoh", "pandai", "malas", "lambat", 'B', "EASY");
        addSeed("BM", "Antonim bagi perkataan 'jujur' ialah...",
                "ikhlas", "amanah", "curang", "setia", 'C', "EASY");
        addSeed("BM", "Perkataan 'berlari' dibentuk dengan menggunakan...",
                "awalan", "akhiran", "apitan", "sisipan", 'A', "EASY");
        addSeed("BM", "Perkataan 'kebersihan' dibentuk dengan menggunakan...",
                "awalan", "akhiran", "apitan", "sisipan", 'C', "MEDIUM");
        addSeed("BM", "Simpulan bahasa 'kaki bangku' bermaksud...",
                "orang yang suka berjalan", "orang yang tidak pandai bermain bola", "orang yang rajin", "tukang kayu", 'B', "MEDIUM");
        addSeed("BM", "Pilih ayat yang betul.",
                "Para-para pelajar berkumpul di dewan.", "Para pelajar berkumpul di dewan.", "Para pelajar-pelajar berkumpul di dewan.", "Pelajar-pelajar para berkumpul di dewan.", 'B', "MEDIUM");
        addSeed("BM", "Peribahasa 'seperti katak di bawah tempurung' merujuk kepada orang yang...",
                "berpengetahuan luas", "berpandangan sempit", "suka melompat", "rajin bekerja", 'B', "EASY");
        addSeed("BM", "Kata ganda 'sayur-mayur' ialah contoh...",
                "gandaan penuh", "gandaan separa", "gandaan berentak", "bukan kata ganda", 'C', "MEDIUM");
        addSeed("BM", "Pilih ayat pasif.",
                "Ali menendang bola itu.", "Bola itu ditendang oleh Ali.", "Ali sedang bermain bola.", "Bola itu bulat.", 'B', "EASY");
        addSeed("BM", "Perkataan 'bahawa' dalam ayat 'Dia berkata bahawa dia akan datang.' ialah...",
                "kata hubung", "kata sendi nama", "kata adjektif", "kata seru", 'A', "MEDIUM");
        addSeed("BM", "Perkataan 'lelaki' ialah gandaan separa bagi kata dasar...",
                "laki", "leka", "lela", "kaki", 'A', "HARD");

        addSeed("BI", "Choose the correct sentence.",
                "She has lived here since 2015.", "She is living here since 2015.", "She lives here since 2015.", "She living here since 2015.", 'A', "MEDIUM");
        addSeed("BI", "Which word is a synonym of 'enormous'?",
                "tiny", "huge", "quiet", "early", 'B', "EASY");
        addSeed("BI", "Choose the passive form of 'The teacher marks the papers.'",
                "The papers are marked by the teacher.", "The papers were marked by the teacher.", "The papers is marked by the teacher.", "The papers marking by the teacher.", 'A', "MEDIUM");
        addSeed("BI", "If I ___ you, I would study harder.",
                "was being", "were", "am", "be", 'B', "MEDIUM");
        addSeed("BI", "Choose the reported speech for: He said, 'I am tired.'",
                "He said that he was tired.", "He said that I am tired.", "He said he is tired yesterday.", "He says I was tired.", 'A', "MEDIUM");
        addSeed("BI", "What is the opposite of 'generous'?",
                "selfish", "kind", "giving", "friendly", 'A', "EASY");
        addSeed("BI", "Choose the correct preposition: She is good ___ mathematics.",
                "in", "on", "at", "for", 'C', "EASY");
        addSeed("BI", "Which sentence uses the article correctly?",
                "He is a honest man.", "She studies at an university.", "He is an honest man.", "I waited for a hour.", 'C', "MEDIUM");
        addSeed("BI", "Which closing is most suitable for an informal email to a friend?",
                "Yours faithfully", "Best wishes", "To whom it may concern", "Yours obediently", 'B', "EASY");
        addSeed("BI", "Neither the students nor the teacher ___ ready.",
                "were", "are", "was", "be", 'C', "HARD");

        addSeed("SEJ", "Persekutuan Tanah Melayu mencapai kemerdekaan pada...",
                "31 Ogos 1957", "16 September 1963", "1 Februari 1948", "9 Ogos 1965", 'A', "EASY");
        addSeed("SEJ", "Malaysia dibentuk pada...",
                "31 Ogos 1957", "16 September 1963", "1 April 1946", "9 Ogos 1965", 'B', "EASY");
        addSeed("SEJ", "Siapakah Perdana Menteri pertama Persekutuan Tanah Melayu?",
                "Tunku Abdul Rahman", "Tun Abdul Razak", "Tun Hussein Onn", "Tun Dr. Ismail", 'A', "EASY");
        addSeed("SEJ", "Malayan Union diperkenalkan oleh British pada tahun...",
                "1945", "1946", "1948", "1957", 'B', "EASY");
        addSeed("SEJ", "Parti yang ditubuhkan pada 11 Mei 1946 untuk menentang Malayan Union ialah...",
                "UMNO", "MCA", "MIC", "PAS", 'A', "MEDIUM");
        addSeed("SEJ", "Menurut Perlembagaan Persekutuan, Islam ialah...",
                "agama negeri Melaka sahaja", "agama bagi Persekutuan", "agama pilihan rakyat", "tidak disebut dalam Perlembagaan", 'B', "MEDIUM");
        addSeed("SEJ", "Singapura berpisah daripada Malaysia pada...",
                "31 Ogos 1963", "16 September 1963", "9 Ogos 1965", "13 Mei 1969", 'C', "MEDIUM");
        addSeed("SEJ", "Rukun Negara diisytiharkan pada tahun...",
                "1957", "1963", "1969", "1970", 'D', "MEDIUM");
        addSeed("SEJ", "Prinsip pertama Rukun Negara ialah...",
                "Kepercayaan kepada Tuhan", "Kesetiaan kepada Raja dan Negara", "Keluhuran Perlembagaan", "Kesopanan dan Kesusilaan", 'A', "EASY");
        addSeed("SEJ", "Persekutuan Tanah Melayu 1948 menggantikan...",
                "Negeri-negeri Selat", "Malayan Union", "Negeri-negeri Melayu Bersekutu", "Malaysia", 'B', "MEDIUM");
        addSeed("SEJ", "Suruhanjaya yang menggubal Perlembagaan Persekutuan Tanah Melayu 1957 diketuai oleh...",
                "Lord Reid", "Lord Cobbold", "Sir Gerald Templer", "Sir Harold MacMichael", 'A', "HARD");

        addSeed("MATH", "Solve 2x + 5 = 13.",
                "x = 3", "x = 4", "x = 9", "x = 6.5", 'B', "EASY");
        addSeed("MATH", "Simplify 3^4 x 3^2.",
                "3^6", "3^8", "9^6", "3^2", 'A', "EASY");
        addSeed("MATH", "What is the gradient of the line joining (1, 2) and (3, 8)?",
                "2", "3", "4", "6", 'B', "EASY");
        addSeed("MATH", "Find the median of 3, 7, 9, 4, 6.",
                "6", "7", "5.8", "9", 'A', "EASY");
        addSeed("MATH", "A fair die is rolled once. What is the probability of getting an even number?",
                "1/6", "1/3", "1/2", "2/3", 'C', "EASY");
        addSeed("MATH", "Convert 13 (base 10) to base 2.",
                "1011", "1101", "1110", "1001", 'B', "MEDIUM");
        addSeed("MATH", "Factorise x^2 - 5x + 6.",
                "(x + 2)(x + 3)", "(x - 2)(x - 3)", "(x - 1)(x - 6)", "(x + 1)(x - 6)", 'B', "MEDIUM");
        addSeed("MATH", "RM1000 is saved at 4% simple interest per year. What is the interest after 3 years?",
                "RM40", "RM120", "RM1120", "RM124.86", 'B', "MEDIUM");
        addSeed("MATH", "The two shorter sides of a right-angled triangle are 6 cm and 8 cm. The hypotenuse is...",
                "10 cm", "12 cm", "14 cm", "48 cm", 'A', "EASY");
        addSeed("MATH", "Solve the simultaneous equations x + y = 7 and x - y = 1.",
                "x = 3, y = 4", "x = 4, y = 3", "x = 5, y = 2", "x = 6, y = 1", 'B', "MEDIUM");
        addSeed("MATH", "What is the negation of 'All prime numbers are odd'?",
                "Some prime numbers are not odd", "No prime numbers are odd", "All prime numbers are even", "Some prime numbers are odd", 'A', "HARD");

        addSeed("MORAL", "Memulangkan dompet yang dijumpai kepada pemiliknya menunjukkan nilai...",
                "kejujuran", "keberanian", "kesederhanaan", "kerajinan", 'A', "EASY");
        addSeed("MORAL", "Menghormati ibu bapa ialah nilai dalam hubungan dengan...",
                "keluarga", "alam sekitar", "negara", "masyarakat antarabangsa", 'A', "EASY");
        addSeed("MORAL", "Mengitar semula barangan terpakai mencerminkan nilai...",
                "kasih sayang terhadap alam sekitar", "kebebasan", "ketamakan", "kesombongan", 'A', "EASY");
        addSeed("MORAL", "Sikap bertolak ansur dalam masyarakat majmuk penting untuk...",
                "mengekalkan perpaduan dan keharmonian", "menambah persaingan antara kaum", "mengasingkan kaum", "membebaskan diri daripada peraturan", 'A', "EASY");
        addSeed("MORAL", "Mematuhi undang-undang jalan raya menunjukkan sikap...",
                "bertanggungjawab", "mementingkan diri", "tamak", "sombong", 'A', "EASY");
        addSeed("MORAL", "Apakah maksud empati?",
                "Memahami dan merasai perasaan orang lain", "Mementingkan diri sendiri", "Bersaing dengan orang lain", "Mengabaikan masalah orang lain", 'A', "EASY");
        addSeed("MORAL", "Rakan anda dibuli di media sosial. Tindakan paling wajar ialah...",
                "Berkongsi hantaran buli itu", "Membalas dengan menghina pembuli", "Melaporkan kepada guru atau ibu bapa dan menyokong rakan itu", "Berdiam diri", 'C', "MEDIUM");
        addSeed("MORAL", "Menyertai gotong-royong di kawasan perumahan mencerminkan nilai...",
                "kerjasama", "kebebasan", "persaingan", "kemewahan", 'A', "EASY");
        addSeed("MORAL", "Prinsip Rukun Negara yang berkaitan dengan menghormati Yang di-Pertuan Agong ialah...",
                "Kepercayaan kepada Tuhan", "Kesetiaan kepada Raja dan Negara", "Kedaulatan Undang-undang", "Kesopanan dan Kesusilaan", 'B', "MEDIUM");
        addSeed("MORAL", "Seorang pelajar menolak ajakan rakan untuk meniru dalam peperiksaan. Nilai yang ditunjukkan ialah...",
                "integriti", "kemewahan", "kebergantungan", "ketamakan", 'A', "MEDIUM");

        addSeed("ADDMATH", "Given f(x) = 2x + 3, find f(4).",
                "8", "11", "14", "9", 'B', "EASY");
        addSeed("ADDMATH", "Find dy/dx if y = 3x^2.",
                "3x", "6x", "6x^2", "x^3", 'B', "EASY");
        addSeed("ADDMATH", "What are the roots of x^2 - 4x + 3 = 0?",
                "1 and 3", "-1 and -3", "2 and 2", "-1 and 3", 'A', "EASY");
        addSeed("ADDMATH", "Evaluate log2(8).",
                "2", "3", "4", "8", 'B', "EASY");
        addSeed("ADDMATH", "x^2 + 4x + k = 0 has two equal roots. Find k.",
                "2", "4", "8", "16", 'B', "MEDIUM");
        addSeed("ADDMATH", "Find the integral of 4x^3 dx.",
                "12x^2 + c", "x^4 + c", "4x^4 + c", "x^3 + c", 'B', "MEDIUM");
        addSeed("ADDMATH", "Given f(x) = x + 2 and g(x) = 3x, find fg(x).",
                "3x + 2", "3x + 6", "4x + 2", "3x^2 + 2", 'A', "MEDIUM");
        addSeed("ADDMATH", "What is the 5th term of the arithmetic progression 3, 7, 11, ...?",
                "15", "19", "23", "20", 'B', "EASY");
        addSeed("ADDMATH", "Convert pi radians to degrees.",
                "90 degrees", "180 degrees", "270 degrees", "360 degrees", 'B', "EASY");
        addSeed("ADDMATH", "Solve 2^x = 32.",
                "x = 4", "x = 5", "x = 6", "x = 16", 'B', "EASY");
        addSeed("ADDMATH", "Find the sum to infinity of the geometric progression 8, 4, 2, ...",
                "14", "15", "16", "32", 'C', "HARD");
        addSeed("ADDMATH", "In how many ways can 3 books, chosen from 5 different books, be arranged in a row?",
                "10", "20", "60", "125", 'C', "HARD");

        addSeed("PHY", "What is the SI unit of force?",
                "joule", "newton", "watt", "pascal", 'B', "EASY");
        addSeed("PHY", "Which of these is a vector quantity?",
                "speed", "mass", "velocity", "time", 'C', "EASY");
        addSeed("PHY", "A car accelerates uniformly from rest to 20 m/s in 5 s. What is its acceleration?",
                "4 m/s^2", "5 m/s^2", "15 m/s^2", "100 m/s^2", 'A', "EASY");
        addSeed("PHY", "What force is needed to accelerate a 2 kg mass at 3 m/s^2?",
                "1.5 N", "5 N", "6 N", "9 N", 'C', "EASY");
        addSeed("PHY", "A 12 V battery is connected across a 4 ohm resistor. What is the current?",
                "0.33 A", "3 A", "16 A", "48 A", 'B', "EASY");
        addSeed("PHY", "Which phenomenon makes a straw look bent in a glass of water?",
                "reflection", "refraction", "diffraction", "interference", 'B', "EASY");
        addSeed("PHY", "What is the momentum of a 2 kg object moving at 5 m/s?",
                "2.5 kg m/s", "7 kg m/s", "10 kg m/s", "25 kg m/s", 'C', "MEDIUM");
        addSeed("PHY", "Pressure in a liquid depends on...",
                "the depth and density of the liquid", "the shape of the container", "the surface area of the container", "the volume of the liquid", 'A', "MEDIUM");
        addSeed("PHY", "Two 6 ohm resistors are connected in parallel. What is the effective resistance?",
                "12 ohm", "6 ohm", "3 ohm", "1.5 ohm", 'C', "MEDIUM");
        addSeed("PHY", "A wave has a frequency of 50 Hz and a wavelength of 2 m. What is its speed?",
                "25 m/s", "52 m/s", "100 m/s", "200 m/s", 'C', "MEDIUM");
        addSeed("PHY", "Which radiation is stopped by a sheet of paper?",
                "alpha", "beta", "gamma", "X-ray", 'A', "MEDIUM");
        addSeed("PHY", "How much heat raises 2 kg of water by 10 degrees C? (c = 4200 J per kg per degree C)",
                "8400 J", "42000 J", "84000 J", "840000 J", 'C', "HARD");

        addSeed("CHEM", "The proton number of an atom is the number of...",
                "neutrons", "protons", "electrons in the outer shell", "protons and neutrons", 'B', "EASY");
        addSeed("CHEM", "What is the chemical formula of water?",
                "H2O", "HO2", "H2O2", "OH", 'A', "EASY");
        addSeed("CHEM", "What is the pH of a neutral solution at 25 degrees C?",
                "0", "1", "7", "14", 'C', "EASY");
        addSeed("CHEM", "Elements in the same group of the Periodic Table have the same number of...",
                "protons", "neutrons", "valence electrons", "shells", 'C', "MEDIUM");
        addSeed("CHEM", "Which gas is released when zinc reacts with dilute hydrochloric acid?",
                "oxygen", "hydrogen", "chlorine", "carbon dioxide", 'B', "EASY");
        addSeed("CHEM", "How many moles are in 36 g of water? (H = 1, O = 16)",
                "1 mol", "2 mol", "18 mol", "36 mol", 'B', "MEDIUM");
        addSeed("CHEM", "What type of bond is found in sodium chloride?",
                "ionic bond", "covalent bond", "metallic bond", "hydrogen bond", 'A', "EASY");
        addSeed("CHEM", "Group 18 elements are unreactive because they...",
                "are gases", "have a stable duplet or octet electron arrangement", "have many protons", "are found in air", 'B', "MEDIUM");
        addSeed("CHEM", "In terms of electron transfer, oxidation is...",
                "gain of electrons", "loss of electrons", "gain of protons", "loss of neutrons", 'B', "MEDIUM");
        addSeed("CHEM", "What is the electron arrangement of a sodium atom (proton number 11)?",
                "2.8.1", "2.9", "2.8.2", "2.1.8", 'A', "MEDIUM");
        addSeed("CHEM", "Which substance is a strong alkali?",
                "sodium hydroxide", "ammonia solution", "ethanoic acid", "sodium chloride", 'A', "MEDIUM");
        addSeed("CHEM", "What is the volume of 0.5 mol of gas at STP? (molar volume = 22.4 dm^3/mol)",
                "5.6 dm^3", "11.2 dm^3", "22.4 dm^3", "44.8 dm^3", 'B', "HARD");

        addSeed("BIO", "In which organelle does aerobic respiration take place?",
                "nucleus", "ribosome", "mitochondrion", "chloroplast", 'C', "EASY");
        addSeed("BIO", "Which structure is found in plant cells but not in animal cells?",
                "nucleus", "cell membrane", "cell wall", "mitochondrion", 'C', "EASY");
        addSeed("BIO", "What is the basic unit of life?",
                "tissue", "organ", "cell", "system", 'C', "EASY");
        addSeed("BIO", "Which enzyme digests starch in the mouth?",
                "pepsin", "lipase", "salivary amylase", "trypsin", 'C', "EASY");
        addSeed("BIO", "Movement of water molecules across a partially permeable membrane from a dilute to a concentrated solution is called...",
                "diffusion", "osmosis", "active transport", "phagocytosis", 'B', "EASY");
        addSeed("BIO", "What are the products of photosynthesis?",
                "glucose and oxygen", "carbon dioxide and water", "glucose and carbon dioxide", "oxygen and water", 'A', "EASY");
        addSeed("BIO", "Which type of cell division produces gametes?",
                "mitosis", "meiosis", "binary fission", "budding", 'B', "MEDIUM");
        addSeed("BIO", "Which blood component helps blood to clot?",
                "red blood cells", "white blood cells", "platelets", "plasma proteins only", 'C', "EASY");
        addSeed("BIO", "Human red blood cells have no nucleus. What is the advantage?",
                "They live longer", "More space to carry haemoglobin and oxygen", "They can divide faster", "They can fight germs", 'B', "MEDIUM");
        addSeed("BIO", "Which part of the brain controls balance and coordination?",
                "cerebrum", "cerebellum", "medulla oblongata", "hypothalamus", 'B', "MEDIUM");
        addSeed("BIO", "Which organ produces insulin?",
                "liver", "pancreas", "kidney", "stomach", 'B', "MEDIUM");
        addSeed("BIO", "Two heterozygous tall plants (Tt x Tt) are crossed. What is the ratio of tall to short offspring?",
                "1:1", "3:1", "1:2:1", "9:3:3:1", 'B', "HARD");
    }

    /** Helper for {@link #seedSampleData()}. */
    private void addSeed(String subject, String text, String a, String b, String c, String d, char answer, String difficulty) {
        String id = String.format("Q%03d", questionCount + 1);
        questions[questionCount++] = new Question(id, subject, text, a, b, c, d, answer, difficulty, "tutor1", "MANUAL");
    }
}
