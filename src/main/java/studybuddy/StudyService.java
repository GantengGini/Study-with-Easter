package studybuddy;

import java.util.Random;

/**
 * The backend "service layer" of StudywithEaster. Every business rule and every
 * AI feature lives here, so the Swing GUI (frontend) and the text menu both
 * call the same Java methods. Invalid situations are reported by throwing
 * custom exceptions, which the frontends catch and show to the user.
 */
public class StudyService {

    /** Allowed difficulty levels. */
    public static final String[] DIFFICULTIES = {"EASY", "MEDIUM", "HARD"};

    /** Allowed account roles. */
    public static final String[] ROLES = {"STUDENT", "TUTOR", "ADMIN"};

    private static final Random RANDOM = new Random();

    private final DataStore store;
    private final AIHelper ai;

    /**
     * @param store data store holding all records
     * @param ai    helper used for every AI request
     */
    public StudyService(DataStore store, AIHelper ai) {
        this.store = store;
        this.ai = ai;
    }

    public DataStore getStore() {
        return store;
    }

    public AIHelper getAI() {
        return ai;
    }

    // =================================================================
    // Accounts
    // =================================================================

    /**
     * Checks a username and password.
     *
     * @return the logged-in user
     * @throws AuthenticationException if the username or password is wrong
     */
    public User login(String username, String password) throws AuthenticationException {
        User user = store.findUser(username.trim());
        if (user == null || !user.checkPassword(password)) {
            throw new AuthenticationException("incorrect username or password.");
        }
        ai.setCurrentUser(user.getUsername());
        return user;
    }

    /** Clears the current user from the AI log. */
    public void logout() {
        ai.setCurrentUser("guest");
    }

    /**
     * Creates a new account of any role.
     *
     * @param role     "STUDENT", "TUTOR" or "ADMIN"
     * @param extra    programme (student) or department (tutor); ignored for admin
     * @return the new user
     * @throws InvalidInputException     if any field is invalid
     * @throws DuplicateRecordException  if the username is taken
     * @throws StorageFullException      if the user array is full
     */
    public User createUser(String role, String username, String password, String fullName, String extra)
            throws InvalidInputException, DuplicateRecordException, StorageFullException {
        username = username.trim();
        fullName = FileManager.clean(fullName);
        extra = FileManager.clean(extra);
        User.validateUsername(username);
        User.validatePassword(password);
        requireText(fullName, "full name");
        if (store.findUser(username) != null) {
            throw new DuplicateRecordException("the username '" + username + "' is already taken.");
        }
        User user;
        switch (role) {
            case "STUDENT":
                requireText(extra, "programme");
                user = new Student(username, User.hashPassword(password), fullName, extra);
                break;
            case "TUTOR":
                requireText(extra, "department");
                user = new Tutor(username, User.hashPassword(password), fullName, extra);
                break;
            case "ADMIN":
                user = new Admin(username, User.hashPassword(password), fullName);
                break;
            default:
                throw new InvalidInputException("unknown role '" + role + "'.");
        }
        store.addUser(user);
        return user;
    }

    /**
     * Self-registration for new students.
     *
     * @return the new student
     */
    public Student registerStudent(String username, String password, String fullName, String programme)
            throws InvalidInputException, DuplicateRecordException, StorageFullException {
        return (Student) createUser("STUDENT", username, password, fullName, programme);
    }

    /**
     * @return the user with that username
     * @throws RecordNotFoundException if there is no such user
     */
    public User findUserOrThrow(String username) throws RecordNotFoundException {
        User user = store.findUser(username.trim());
        if (user == null) {
            throw new RecordNotFoundException("user '" + username + "' does not exist.");
        }
        return user;
    }

    /**
     * Deletes an account. Rules: an admin cannot delete themselves or the
     * last admin, and a tutor who still owns subjects cannot be deleted.
     *
     * @param currentAdmin the admin performing the action
     * @throws RecordNotFoundException   if the user does not exist
     * @throws PermissionDeniedException if a business rule forbids it
     */
    public void deleteUser(User currentAdmin, String username)
            throws RecordNotFoundException, PermissionDeniedException {
        User user = checkCanDeleteUser(currentAdmin, username);
        store.deleteUser(user.getUsername());
    }

    /**
     * Checks the delete-user business rules without deleting anything, so the
     * GUI can show the problem before asking "are you sure?".
     *
     * @return the user that may be deleted
     */
    public User checkCanDeleteUser(User currentAdmin, String username)
            throws RecordNotFoundException, PermissionDeniedException {
        User user = findUserOrThrow(username);
        if (user == currentAdmin) {
            throw new PermissionDeniedException("you cannot delete your own account while logged in.");
        }
        if (user instanceof Admin && store.countUsersByRole("ADMIN") <= 1) {
            throw new PermissionDeniedException("the last admin account cannot be deleted.");
        }
        if (user instanceof Tutor && store.getSubjectsByTutor(user.getUsername()).length > 0) {
            throw new PermissionDeniedException("this tutor still owns subjects. Reassign them first.");
        }
        return user;
    }

    /**
     * Admin sets a new password for any user.
     */
    public void resetPassword(String username, String newPassword)
            throws RecordNotFoundException, InvalidInputException {
        User user = findUserOrThrow(username);
        User.validatePassword(newPassword);
        user.setPassword(newPassword);
        store.saveUsers();
    }

    /**
     * A logged-in user changes their own password.
     *
     * @throws AuthenticationException if the current password is wrong
     * @throws InvalidInputException   if the new password is invalid or not confirmed
     */
    public void changePassword(User user, String currentPassword, String newPassword, String confirm)
            throws AuthenticationException, InvalidInputException {
        if (!user.checkPassword(currentPassword)) {
            throw new AuthenticationException("your current password is incorrect.");
        }
        User.validatePassword(newPassword);
        if (!newPassword.equals(confirm)) {
            throw new InvalidInputException("the two new passwords do not match.");
        }
        user.setPassword(newPassword);
        store.saveUsers();
    }

    /** @return every tutor account in an exact-size array */
    public Tutor[] getAllTutors() {
        int count = store.countUsersByRole("TUTOR");
        Tutor[] tutors = new Tutor[count];
        int k = 0;
        for (int i = 0; i < store.getUserCount(); i++) {
            if (store.getUser(i) instanceof Tutor) {
                tutors[k++] = (Tutor) store.getUser(i);
            }
        }
        return tutors;
    }

    // =================================================================
    // Subjects
    // =================================================================

    /**
     * A tutor creates a subject that they will own.
     *
     * @return the new subject
     */
    public Subject addSubject(Tutor tutor, String code, String name, String description)
            throws InvalidInputException, DuplicateRecordException, StorageFullException {
        code = code.trim().toUpperCase().replace(" ", "");
        if (code.isEmpty() || code.length() > 10) {
            throw new InvalidInputException("subject code must be 1 to 10 characters.");
        }
        requireText(name, "subject name");
        requireText(description, "description");
        if (store.findSubject(code) != null) {
            throw new DuplicateRecordException("a subject with code " + code + " already exists.");
        }
        Subject subject = new Subject(code, FileManager.clean(name), FileManager.clean(description), tutor.getUsername());
        store.addSubject(subject);
        return subject;
    }

    /**
     * @return the subject with that code
     * @throws RecordNotFoundException if it does not exist
     */
    public Subject findSubjectOrThrow(String code) throws RecordNotFoundException {
        Subject subject = store.findSubject(code.trim());
        if (subject == null) {
            throw new RecordNotFoundException("subject '" + code + "' does not exist.");
        }
        return subject;
    }

    /**
     * Admin moves a subject to another tutor.
     *
     * @throws InvalidInputException if the new owner is not a tutor
     */
    public void reassignSubject(String code, String tutorUsername)
            throws RecordNotFoundException, InvalidInputException {
        Subject subject = findSubjectOrThrow(code);
        User user = findUserOrThrow(tutorUsername);
        if (!(user instanceof Tutor)) {
            throw new InvalidInputException(user.getUsername() + " is not a tutor.");
        }
        subject.setTutorUsername(user.getUsername());
        store.saveSubjects();
    }

    /** Admin deletes a subject and all of its questions. */
    public void deleteSubject(String code) throws RecordNotFoundException {
        Subject subject = findSubjectOrThrow(code);
        store.deleteSubject(subject.getCode());
    }

    // =================================================================
    // Questions
    // =================================================================

    /**
     * Business rule: tutors may only change questions of subjects they own.
     *
     * @throws PermissionDeniedException if the tutor does not own the subject
     */
    private void checkOwner(Tutor tutor, Subject subject) throws PermissionDeniedException {
        if (!subject.getTutorUsername().equalsIgnoreCase(tutor.getUsername())) {
            throw new PermissionDeniedException("you can only change questions in subjects you own ("
                    + subject.getCode() + " belongs to " + subject.getTutorUsername() + ").");
        }
    }

    /**
     * Adds a question to a subject owned by the tutor.
     *
     * @param source "MANUAL" or "AI"
     * @return the saved question with its new ID
     */
    public Question addQuestion(Tutor tutor, String subjectCode, String text, String a, String b, String c,
            String d, char answer, String difficulty, String source)
            throws InvalidInputException, RecordNotFoundException, PermissionDeniedException, StorageFullException {
        Subject subject = findSubjectOrThrow(subjectCode);
        checkOwner(tutor, subject);
        requireText(text, "question text");
        requireText(a, "option A");
        requireText(b, "option B");
        requireText(c, "option C");
        requireText(d, "option D");
        answer = Character.toUpperCase(answer);
        if (Question.LETTERS.indexOf(answer) < 0) {
            throw new InvalidInputException("the correct answer must be A, B, C or D.");
        }
        if (!isDifficulty(difficulty)) {
            throw new InvalidInputException("difficulty must be EASY, MEDIUM or HARD.");
        }
        Question q = new Question(store.nextQuestionId(), subject.getCode(), FileManager.clean(text),
                FileManager.clean(a), FileManager.clean(b), FileManager.clean(c), FileManager.clean(d),
                answer, difficulty, tutor.getUsername(), source);
        store.addQuestion(q);
        return q;
    }

    /** Adds a reviewed AI draft question to the bank. */
    public Question addDraftQuestion(Tutor tutor, Question draft)
            throws InvalidInputException, RecordNotFoundException, PermissionDeniedException, StorageFullException {
        return addQuestion(tutor, draft.getSubjectCode(), draft.getText(), draft.getOption('A'), draft.getOption('B'),
                draft.getOption('C'), draft.getOption('D'), draft.getAnswer(), draft.getDifficulty(), "AI");
    }

    /**
     * Deletes a question from a subject owned by the tutor.
     */
    public void deleteQuestion(Tutor tutor, String questionId)
            throws RecordNotFoundException, PermissionDeniedException {
        Question q = checkCanDeleteQuestion(tutor, questionId);
        store.deleteQuestion(q.getId());
    }

    /**
     * Checks that the question exists and belongs to one of the tutor's subjects.
     *
     * @return the question that may be deleted
     */
    public Question checkCanDeleteQuestion(Tutor tutor, String questionId)
            throws RecordNotFoundException, PermissionDeniedException {
        Question q = store.findQuestion(questionId.trim());
        if (q == null) {
            throw new RecordNotFoundException("question '" + questionId + "' does not exist.");
        }
        checkOwner(tutor, findSubjectOrThrow(q.getSubjectCode()));
        return q;
    }

    /** @return true if the text is EASY, MEDIUM or HARD */
    private boolean isDifficulty(String difficulty) {
        for (int i = 0; i < DIFFICULTIES.length; i++) {
            if (DIFFICULTIES[i].equals(difficulty)) {
                return true;
            }
        }
        return false;
    }

    // =================================================================
    // Quizzes
    // =================================================================

    /**
     * Picks random questions for a quiz (Fisher-Yates shuffle on a copy).
     *
     * @param count number of questions wanted
     * @return the questions to ask
     * @throws InvalidInputException if the subject has no questions or count is out of range
     */
    public Question[] startQuiz(String subjectCode, int count) throws RecordNotFoundException, InvalidInputException {
        Subject subject = findSubjectOrThrow(subjectCode);
        Question[] pool = store.getQuestionsBySubject(subject.getCode());
        if (pool.length == 0) {
            throw new InvalidInputException(subject.getName() + " has no questions yet. Ask your tutor to add some.");
        }
        if (count < 1 || count > pool.length) {
            throw new InvalidInputException("choose between 1 and " + pool.length + " questions.");
        }
        for (int i = pool.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            Question temp = pool[i];
            pool[i] = pool[j];
            pool[j] = temp;
        }
        Question[] chosen = new Question[count];
        for (int i = 0; i < count; i++) {
            chosen[i] = pool[i];
        }
        return chosen;
    }

    /**
     * Marks a finished quiz and saves the attempt.
     *
     * @param answers the letter chosen for each question
     * @return the saved attempt
     * @throws InvalidInputException if a question was not answered
     */
    public QuizAttempt submitQuiz(Student student, String subjectCode, Question[] questions, char[] answers)
            throws InvalidInputException, StorageFullException {
        return submitQuiz(student, subjectCode, questions, answers, false);
    }

    /**
     * Marks a quiz and saves the attempt.
     *
     * @param allowBlank true for a timed paper, where unanswered questions count as wrong
     */
    public QuizAttempt submitQuiz(Student student, String subjectCode, Question[] questions, char[] answers,
            boolean allowBlank) throws InvalidInputException, StorageFullException {
        if (answers.length != questions.length) {
            throw new InvalidInputException("the number of answers does not match the number of questions.");
        }
        int score = 0;
        String wrongIds = "";
        for (int i = 0; i < questions.length; i++) {
            if (!allowBlank && Question.LETTERS.indexOf(answers[i]) < 0) {
                throw new InvalidInputException("question " + (i + 1) + " has not been answered.");
            }
            if (questions[i].isCorrect(answers[i])) {
                score++;
            } else {
                wrongIds += (wrongIds.isEmpty() ? "" : ",") + questions[i].getId();
            }
        }
        QuizAttempt attempt = new QuizAttempt(store.nextAttemptId(), student.getUsername(), subjectCode.toUpperCase(),
                score, questions.length, FileManager.now(), wrongIds);
        store.addAttempt(attempt);
        recordMistakes(student.getUsername(), questions, answers);
        return attempt;
    }

    /**
     * @param percent score percentage
     * @return a short motivational message
     */
    public static String getFeedback(double percent) {
        if (percent >= 80) {
            return "Excellent work! You have a strong understanding of this subject.";
        } else if (percent >= 60) {
            return "Good job! Review the questions you missed to improve further.";
        } else if (percent >= 40) {
            return "Fair attempt. Try creating a study plan to focus on weak areas.";
        } else {
            return "Keep going! Revise the basics and try the quiz again.";
        }
    }

    // =================================================================
    // AI feature 1: AI tutor
    // =================================================================

       /**
     * Asks the AI tutor a question.
     *
     * @param subject subject for context, or null for a general question
     * @return the AI's explanation
     * @throws InvalidInputException if the question is empty
     * @throws AIServiceException    if the AI is unavailable
     */
    public String askTutor(Subject subject, String question) throws InvalidInputException, AIServiceException {
        return askTutor(subject, question, "");
    }

    /** Same, but also sends the earlier chat so the AI can follow the conversation. */
    public String askTutor(Subject subject, String question, String history)
            throws InvalidInputException, AIServiceException {
        requireText(question, "question");
        String prompt = "You are a friendly tutor chatting with a Malaysian Form 4 or Form 5 student preparing for SPM";
        if (subject != null) {
            prompt += " studying \"" + subject.getName() + "\" (" + subject.getDescription() + ")";
        }
        if (!history.isEmpty()) {
            prompt += ".\nConversation so far:\n" + history;
        }
        prompt += ".\nStudent: " + question.trim()
                + "\nReply to the student's latest message in under 200 words.";
        return ai.ask(prompt);
    }

    /**
     * Offline fallback for the AI tutor: questions from the bank that share
     * keywords with the student's question.
     */
    public String offlineTutorHelp(Subject subject, String question) {
        String[] words = question.toLowerCase().split("[^a-z0-9]+");
        String result = "Related practice questions from the StudywithEaster question bank:\n";
        int shown = 0;
        for (int w = 0; w < words.length && shown < 3; w++) {
            if (words[w].length() < 4) {
                continue; // skip short words like "the", "is", "how"
            }
            Question[] matches = store.searchQuestions(words[w]);
            for (int i = 0; i < matches.length && shown < 3; i++) {
                result += "  - " + matches[i].getText() + "\n    Answer: " + matches[i].getOption(matches[i].getAnswer()) + "\n";
                shown++;
            }
        }
        if (shown == 0) {
            result += "  (no related questions found)\n";
        }
        if (subject != null) {
            User tutor = store.findUser(subject.getTutorUsername());
            if (tutor != null) {
                result += "\nTip: you can also ask your tutor, " + tutor.getFullName() + ", about " + subject.getName() + ".";
            }
        }
        return result;
    }

    // =================================================================
    // AI feature 2: explain wrong answers
    // =================================================================

    /**
     * Asks the AI to explain each question the student got wrong.
     *
     * @return the AI explanation
     * @throws AIServiceException if the AI is unavailable
     */
    public String explainMistakes(Subject subject, Question[] questions, char[] answers) throws AIServiceException {
        String prompt = "A student studying \"" + subject.getName() + "\" got these quiz questions wrong.\n"
                + "For each question, explain in 2-3 sentences why the correct answer is right "
                + "and why the student's answer is wrong. Be encouraging.\n\n";
        int n = 0;
        for (int i = 0; i < questions.length; i++) {
            Question q = questions[i];
            if (!q.isCorrect(answers[i])) {
                n++;
                prompt += n + ". " + q.getText() + "\n"
                        + "   A) " + q.getOption('A') + "  B) " + q.getOption('B')
                        + "  C) " + q.getOption('C') + "  D) " + q.getOption('D') + "\n"
                        + "   Student answered: " + answers[i] + ". Correct answer: " + q.getAnswer() + ".\n";
            }
        }
        if (n == 0) {
            return "You answered every question correctly - there is nothing to explain. Well done!";
        }
        return ai.ask(prompt);
    }

    /** Offline fallback: lists the correct answer for each mistake. */
    public String offlineMistakeSummary(Question[] questions, char[] answers) {
        String result = "Correct answers for the questions you missed:\n";
        int n = 0;
        for (int i = 0; i < questions.length; i++) {
            Question q = questions[i];
            if (!q.isCorrect(answers[i])) {
                n++;
                result += "\n" + n + ". " + q.getText() + "\n"
                        + "   You chose: " + answers[i] + ") " + q.getOption(answers[i]) + "\n"
                        + "   Correct:   " + q.getAnswer() + ") " + q.getOption(q.getAnswer()) + "\n";
            }
        }
        return n == 0 ? "You answered every question correctly. Well done!" : result;
    }

    // =================================================================
    // AI feature 3: personalised study plan
    // =================================================================

    /** Checks the study-plan inputs. */
    private void validatePlanInput(int days, int hours) throws InvalidInputException {
        if (days < 1 || days > 30) {
            throw new InvalidInputException("days until exam must be from 1 to 30.");
        }
        if (hours < 1 || hours > 12) {
            throw new InvalidInputException("study hours per day must be from 1 to 12.");
        }
        if (store.getSubjectCount() == 0) {
            throw new InvalidInputException("there are no subjects yet.");
        }
    }

    /**
     * Asks the AI for a day-by-day plan based on the student's quiz averages.
     *
     * @return the plan text
     */
    public String studyPlanAI(Student student, int days, int hours, String goal)
            throws InvalidInputException, AIServiceException {
        validatePlanInput(days, hours);
        String stats = "";
        for (int i = 0; i < store.getSubjectCount(); i++) {
            Subject s = store.getSubject(i);
            double avg = store.getAveragePercent(student.getUsername(), s.getCode());
            stats += "- " + s.getName() + ": "
                    + (avg < 0 ? "no quizzes taken yet" : String.format("average quiz score %.0f%%", avg)) + "\n";
        }
        String prompt = "Create a personalised study plan for a Malaysian secondary school student preparing for SPM.\n"
                + "Days until exam: " + days + ". Study hours per day: " + hours + ".\n"
                + (goal == null || goal.trim().isEmpty() ? "" : "Goal: " + goal.trim() + "\n")
                + "Current performance by subject:\n" + stats
                + "Give a day-by-day plan (Day 1, Day 2, ...). Spend more time on weaker or untested subjects. "
                + "Include one concrete study technique per day. Keep it under 250 words.";
        return ai.ask(prompt);
    }

    /**
     * Offline fallback: sorts subjects from weakest to strongest (selection
     * sort) and rotates the three weakest across the days.
     *
     * @return the plan text
     */
    public String studyPlanOffline(Student student, int days, int hours) throws InvalidInputException {
        validatePlanInput(days, hours);
        Subject[] order = store.getAllSubjects();
        double[] avg = new double[order.length];
        for (int i = 0; i < order.length; i++) {
            avg[i] = store.getAveragePercent(student.getUsername(), order[i].getCode());
        }
        for (int i = 0; i < order.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < order.length; j++) {
                if (avg[j] < avg[min]) {
                    min = j;
                }
            }
            double tempAvg = avg[i];
            avg[i] = avg[min];
            avg[min] = tempAvg;
            Subject tempSubject = order[i];
            order[i] = order[min];
            order[min] = tempSubject;
        }

        String[] techniques = {"active recall with flashcards", "past-year questions",
            "summarise notes in your own words", "teach the topic to a friend", "spaced repetition review"};
        int focusCount = Math.min(3, order.length);
        String plan = "Offline study plan (" + days + " days, " + hours + " hour(s) per day)\n";
        plan += "Focus order (weakest first): ";
        for (int i = 0; i < focusCount; i++) {
            plan += order[i].getName() + (i < focusCount - 1 ? ", " : "\n");
        }
        for (int day = 1; day <= days; day++) {
            if (day == days && days > 1) {
                plan += "Day " + day + ": Final revision of all subjects and one practice quiz each.\n";
            } else {
                plan += "Day " + day + ": " + order[(day - 1) % focusCount].getName() + " - "
                        + techniques[(day - 1) % techniques.length] + ", then take a 5-question StudywithEaster quiz.\n";
            }
        }
        return plan;
    }

    /** Saves a study plan for the student. */
    public StudyPlan savePlan(Student student, int days, String source, String text)
            throws InvalidInputException, StorageFullException {
        requireText(text, "study plan");
        StudyPlan plan = new StudyPlan(student.getUsername(), FileManager.now(), source, days, text.trim());
        store.addPlan(plan);
        return plan;
    }

    // =================================================================
    // AI feature 4: question generator for tutors
    // =================================================================

    /**
     * Asks the AI to draft multiple-choice questions. Drafts are NOT saved;
     * the tutor reviews them and adds the good ones with addDraftQuestion().
     *
     * @return the parsed draft questions (ID "NEW")
     * @throws AIServiceException if the AI is unavailable or returns nothing usable
     */
    public Question[] generateQuestionsAI(Tutor tutor, String subjectCode, String topic, int count, String difficulty)
            throws InvalidInputException, RecordNotFoundException, PermissionDeniedException, AIServiceException {
        Subject subject = findSubjectOrThrow(subjectCode);
        checkOwner(tutor, subject);
        requireText(topic, "topic");
        if (count < 1 || count > 5) {
            throw new InvalidInputException("you can generate 1 to 5 questions at a time.");
        }
        if (!isDifficulty(difficulty)) {
            throw new InvalidInputException("difficulty must be EASY, MEDIUM or HARD.");
        }
        String prompt = "Write " + count + " multiple-choice questions for the university subject \""
                + subject.getName() + "\" on the topic \"" + topic.trim() + "\". Difficulty: " + difficulty + ".\n"
                + "Each question must have exactly 4 options and exactly one correct answer.\n"
                + "Output one question per line in exactly this format, with no numbering, "
                + "no blank lines and no other text:\n"
                + "QUESTION ## OPTION A ## OPTION B ## OPTION C ## OPTION D ## CORRECT LETTER\n"
                + "Example: What is 2 + 3? ## 4 ## 5 ## 6 ## 7 ## B";
        String reply = ai.ask(prompt);

        String[] lines = reply.split("\n");
        Question[] drafts = new Question[lines.length];
        int found = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            try {
                drafts[found] = parseAIQuestion(lines[i], subject.getCode(), difficulty, tutor.getUsername());
                found++;
            } catch (InvalidInputException e) {
                // Skip lines that the AI did not format correctly.
            }
        }
        if (found == 0) {
            throw new AIServiceException("the AI reply could not be turned into questions. Please try again.");
        }
        Question[] result = new Question[found];
        for (int i = 0; i < found; i++) {
            result[i] = drafts[i];
        }
        return result;
    }

    /**
     * Splits "question ## A ## B ## C ## D ## letter" using indexOf and substring.
     *
     * @return a draft question (ID "NEW", source AI)
     * @throws InvalidInputException if the line does not have 6 parts or the letter is invalid
     */
    public static Question parseAIQuestion(String line, String subjectCode, String difficulty, String tutorUsername)
            throws InvalidInputException {
        String[] parts = new String[6];
        int count = 0;
        int start = 0;
        while (count < 6) {
            int sep = line.indexOf("##", start);
            if (sep < 0) {
                parts[count++] = line.substring(start).trim();
                break;
            }
            parts[count++] = line.substring(start, sep).trim();
            start = sep + 2;
        }
        if (count != 6) {
            throw new InvalidInputException("expected 6 parts but found " + count);
        }
        for (int i = 0; i < 6; i++) {
            if (parts[i].isEmpty()) {
                throw new InvalidInputException("part " + (i + 1) + " is empty");
            }
        }
        char letter = Character.toUpperCase(parts[5].charAt(0));
        if (Question.LETTERS.indexOf(letter) < 0) {
            throw new InvalidInputException("answer letter '" + parts[5] + "' is not A-D");
        }
        return new Question("NEW", subjectCode, parts[0], parts[1], parts[2], parts[3], parts[4],
                letter, difficulty, tutorUsername, "AI");
    }

    // =================================================================
    // SPM practice paper (40 questions, timed)
    // =================================================================

    /** Number of questions in an SPM-style objective paper. */
    public static final int SPM_PAPER_QUESTIONS = 40;

    /**
     * Practice time for the SPM-style paper of a subject, in minutes.
     * (A guide for practice only, not an official SPM timing.)
     */
    public static int spmPaperMinutes(String subjectCode) {
        String code = subjectCode.toUpperCase();
        if (code.equals("MATH") || code.equals("ADDMATH")) {
            return 90;
        }
        if (code.equals("SEJ")) {
            return 60;
        }
        return 75;
    }

    /**
     * Builds an SPM-style paper: 40 random questions from the subject,
     * ordered EASY, then MEDIUM, then HARD like a real objective paper.
     *
     * @throws InvalidInputException if the subject has fewer than 40 questions
     */
    public Question[] startSpmPaper(String subjectCode) throws RecordNotFoundException, InvalidInputException {
        Subject subject = findSubjectOrThrow(subjectCode);
        int available = store.countQuestions(subject.getCode());
        if (available < SPM_PAPER_QUESTIONS) {
            throw new InvalidInputException(subject.getName() + " has only " + available
                    + " questions; an SPM paper needs " + SPM_PAPER_QUESTIONS + ".");
        }
        Question[] paper = startQuiz(subject.getCode(), SPM_PAPER_QUESTIONS);
        // Stable insertion sort by difficulty (keeps the random order inside each level).
        for (int i = 1; i < paper.length; i++) {
            Question current = paper[i];
            int j = i - 1;
            while (j >= 0 && difficultyRank(paper[j]) > difficultyRank(current)) {
                paper[j + 1] = paper[j];
                j--;
            }
            paper[j + 1] = current;
        }
        return paper;
    }

    private static int difficultyRank(Question q) {
        for (int i = 0; i < DIFFICULTIES.length; i++) {
            if (DIFFICULTIES[i].equals(q.getDifficulty())) {
                return i;
            }
        }
        return DIFFICULTIES.length;
    }

    // =================================================================
    // Essay practice (BM, English, Sejarah, Pendidikan Moral)
    // =================================================================

    /** Subjects that have an essay section. */
    public static final String[] ESSAY_SUBJECTS = {"BM", "BI", "SEJ", "MORAL"};

    /** Longest essay accepted, in words. */
    public static final int MAX_ESSAY_WORDS = 2000;

    /** Shortest essay that will be marked, in words. */
    public static final int MIN_ESSAY_WORDS = 50;

    /** @return true if the subject has an essay section */
    public static boolean isEssaySubject(String subjectCode) {
        for (int i = 0; i < ESSAY_SUBJECTS.length; i++) {
            if (ESSAY_SUBJECTS[i].equalsIgnoreCase(subjectCode)) {
                return true;
            }
        }
        return false;
    }

    /** Subjects written in Bahasa Melayu get their feedback in Bahasa Melayu. */
    private static boolean isMalaySubject(String subjectCode) {
        return subjectCode.equalsIgnoreCase("BM") || subjectCode.equalsIgnoreCase("SEJ")
                || subjectCode.equalsIgnoreCase("MORAL");
    }

    /** @return the number of words in a text */
    public static int countWords(String text) {
        String t = text == null ? "" : text.trim();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    /**
     * @return the essay questions of a subject that has an essay section
     * @throws InvalidInputException if the subject has no essay section
     */
    public EssayPrompt[] getEssayPrompts(String subjectCode) throws RecordNotFoundException, InvalidInputException {
        Subject subject = findSubjectOrThrow(subjectCode);
        if (!isEssaySubject(subject.getCode())) {
            throw new InvalidInputException(subject.getName() + " does not have an essay section.");
        }
        return store.getEssayPromptsBySubject(subject.getCode());
    }

    /** @throws RecordNotFoundException if no essay question has that ID */
    public EssayPrompt findEssayPromptOrThrow(String id) throws RecordNotFoundException {
        EssayPrompt prompt = store.findEssayPrompt(id.trim());
        if (prompt == null) {
            throw new RecordNotFoundException("essay question '" + id + "' does not exist.");
        }
        return prompt;
    }

    /**
     * Checks that an essay can be marked.
     *
     * @return the number of words
     * @throws InvalidInputException if it is too short or too long
     */
    public int validateEssay(String essay) throws InvalidInputException {
        int words = countWords(essay);
        if (words < MIN_ESSAY_WORDS) {
            throw new InvalidInputException("your essay has " + words + " words; write at least "
                    + MIN_ESSAY_WORDS + " words before submitting.");
        }
        if (words > MAX_ESSAY_WORDS) {
            throw new InvalidInputException("your essay has " + words + " words; the limit is "
                    + MAX_ESSAY_WORDS + ".");
        }
        return words;
    }

    /**
     * Asks the AI to mark an essay. The reply must start with "SCORE: n/max".
     *
     * @return {score, feedback}
     * @throws AIServiceException if the AI is unavailable or its reply has no score
     */
    public String[] markEssayAI(EssayPrompt prompt, String essay) throws AIServiceException, RecordNotFoundException {
        Subject subject = findSubjectOrThrow(prompt.getSubjectCode());
        boolean malay = isMalaySubject(subject.getCode());
        String request = "You are an experienced SPM examiner for " + subject.getName() + " in Malaysia.\n"
                + "Mark this Form 5 student's answer out of " + prompt.getMaxMarks() + " marks.\n"
                + "Task type: " + prompt.getType() + ". Suggested length: at least " + prompt.getMinWords() + " words.\n"
                + "Question:\n" + prompt.getText() + "\n\n"
                + "Student's answer:\n" + essay.trim() + "\n\n"
                + "Judge task fulfilment, content and ideas, organisation, and language accuracy.\n"
                + "The first line of your reply must be exactly: SCORE: <number>/" + prompt.getMaxMarks() + "\n"
                + "Then give: strengths (2 points), how to improve (3 points), and 2 corrected example sentences "
                + "taken from the essay. Keep it under 250 words. "
                + (malay ? "Write the feedback in Bahasa Melayu." : "Write the feedback in English.");
        String reply = ai.ask(request);
        int score = readScore(reply, prompt.getMaxMarks());
        if (score < 0) {
            throw new AIServiceException("the AI reply did not contain a score.");
        }
        String feedback = reply.trim();
        int newline = feedback.indexOf('\n');
        feedback = newline < 0 ? "" : feedback.substring(newline + 1).trim();
        return new String[]{String.valueOf(score), feedback};
    }

    /** Reads "SCORE: n" or "SCORE: n/max" from the AI reply. @return the score, or -1 */
    private static int readScore(String reply, int max) {
        String upper = reply.toUpperCase();
        int at = upper.indexOf("SCORE");
        if (at < 0) {
            at = upper.indexOf("MARKAH");
        }
        if (at < 0) {
            return -1;
        }
        int i = at;
        while (i < upper.length() && !Character.isDigit(upper.charAt(i))) {
            i++;
        }
        int start = i;
        while (i < upper.length() && Character.isDigit(upper.charAt(i))) {
            i++;
        }
        if (start == i || i - start > 3) {
            return -1;
        }
        int score = Integer.parseInt(upper.substring(start, i));
        return Math.max(0, Math.min(max, score));
    }

    /**
     * Offline fallback when the AI is unavailable: an estimated mark from
     * length, paragraphs, linking words and sentence length, plus a checklist.
     *
     * @return {score, feedback}
     */
    public String[] markEssayOffline(EssayPrompt prompt, String essay) {
        boolean malay = isMalaySubject(prompt.getSubjectCode());
        int words = countWords(essay);
        int max = prompt.getMaxMarks();

        String[] paragraphs = essay.trim().split("\\n\\s*\\n");
        int paragraphCount = 0;
        for (int i = 0; i < paragraphs.length; i++) {
            if (!paragraphs[i].trim().isEmpty()) {
                paragraphCount++;
            }
        }
        String[] linkers = malay
                ? new String[]{"selain itu", "seterusnya", "di samping itu", "oleh itu", "oleh sebab itu", "contohnya",
                    "misalnya", "kesimpulannya", "akhir sekali", "pertama", "namun", "walau bagaimanapun", "tuntasnya"}
                : new String[]{"furthermore", "moreover", "in addition", "however", "therefore", "for example",
                    "for instance", "in conclusion", "firstly", "secondly", "finally", "as a result", "on the other hand"};
        String lower = essay.toLowerCase();
        int linkerCount = 0;
        for (int i = 0; i < linkers.length; i++) {
            if (lower.contains(linkers[i])) {
                linkerCount++;
            }
        }
        String[] sentences = essay.trim().split("[.!?]+\\s*");
        double avgSentence = sentences.length == 0 ? 0 : words / (double) sentences.length;

        double lengthPart = Math.min(1.0, words / (double) prompt.getMinWords());
        double paragraphPart = Math.min(1.0, paragraphCount / 4.0);
        double linkerPart = Math.min(1.0, linkerCount / 4.0);
        double sentencePart = (avgSentence >= 8 && avgSentence <= 28) ? 1.0 : 0.5;
        // Content and language cannot be judged offline, so the estimate is capped at 70%.
        int score = (int) Math.round(max * 0.7 * (0.4 * lengthPart + 0.2 * paragraphPart
                + 0.25 * linkerPart + 0.15 * sentencePart));

        String feedback;
        if (malay) {
            feedback = "Anggaran luar talian (AI tidak tersedia): markah ini hanya berdasarkan bentuk karangan, "
                    + "bukan isi dan bahasa.\n"
                    + "- Bilangan perkataan: " + words + " (cadangan sekurang-kurangnya " + prompt.getMinWords() + ")"
                    + (words < prompt.getMinWords() ? " - tambah huraian dan contoh." : " - baik.") + "\n"
                    + "- Perenggan: " + paragraphCount + (paragraphCount < 4
                        ? " - susun kepada pendahuluan, sekurang-kurangnya tiga perenggan isi dan penutup." : " - baik.") + "\n"
                    + "- Penanda wacana: " + linkerCount + (linkerCount < 4
                        ? " - gunakan lebih banyak penanda wacana seperti 'selain itu', 'oleh itu', 'kesimpulannya'." : " - baik.") + "\n"
                    + "- Purata panjang ayat: " + Math.round(avgSentence) + " perkataan"
                    + (sentencePart < 1 ? " - pastikan ayat tidak terlalu pendek atau terlalu panjang." : " - baik.") + "\n"
                    + "Semak semula ejaan, tanda baca dan imbuhan sebelum menghantar.";
        } else {
            feedback = "Offline estimate (AI unavailable): this mark only looks at the shape of the essay, "
                    + "not its content or language.\n"
                    + "- Words: " + words + " (aim for at least " + prompt.getMinWords() + ")"
                    + (words < prompt.getMinWords() ? " - develop your points with more detail and examples." : " - good.") + "\n"
                    + "- Paragraphs: " + paragraphCount + (paragraphCount < 4
                        ? " - use an introduction, at least three body paragraphs and a conclusion." : " - good.") + "\n"
                    + "- Linking words: " + linkerCount + (linkerCount < 4
                        ? " - add linkers such as 'furthermore', 'however', 'in conclusion'." : " - good.") + "\n"
                    + "- Average sentence length: " + Math.round(avgSentence) + " words"
                    + (sentencePart < 1 ? " - vary your sentences; avoid very short or very long ones." : " - good.") + "\n"
                    + "Check spelling, tenses and punctuation before submitting.";
        }
        return new String[]{String.valueOf(score), feedback};
    }

    /**
     * Marks an essay (AI first, offline estimate if the AI fails) and saves it.
     * The AI call runs without holding the lock; only the save is synchronised.
     *
     * @return the saved submission
     */
    public EssaySubmission submitEssay(Student student, String promptId, String essay)
            throws InvalidInputException, RecordNotFoundException, StorageFullException {
        EssayPrompt prompt;
        int words;
        synchronized (this) {
            prompt = findEssayPromptOrThrow(promptId);
            words = validateEssay(essay);
        }
        String[] result;
        String source;
        try {
            result = markEssayAI(prompt, essay);
            source = "AI";
        } catch (AIServiceException e) {
            result = markEssayOffline(prompt, essay);
            result[1] = "AIServiceException: " + e.getMessage() + "\n" + result[1];
            source = "OFFLINE";
        }
        synchronized (this) {
            EssaySubmission submission = new EssaySubmission(store.nextEssaySubmissionId(), student.getUsername(),
                    prompt.getId(), prompt.getSubjectCode(), FileManager.now(), words, Integer.parseInt(result[0]),
                    prompt.getMaxMarks(), source, essay.trim(), result[1]);
            store.addEssaySubmission(submission);
            return submission;
        }
    }

    /**
     * Asks the AI for a new SPM-style essay question and saves it to essays.txt.
     *
     * @return the new essay question
     * @throws AIServiceException if the AI is unavailable
     */
    public EssayPrompt generateEssayPrompt(User user, String subjectCode)
            throws AIServiceException, InvalidInputException, RecordNotFoundException, StorageFullException {
        Subject subject;
        synchronized (this) {
            subject = findSubjectOrThrow(subjectCode);
            if (!isEssaySubject(subject.getCode())) {
                throw new InvalidInputException(subject.getName() + " does not have an essay section.");
            }
        }
        boolean malay = isMalaySubject(subject.getCode());
        String request = "Write ONE new, original SPM-style essay question for Form 5 students in Malaysia for the subject "
                + subject.getName() + " (" + subject.getDescription() + ").\n"
                + (subject.getCode().equals("SEJ")
                    ? "Use a one-line context, then parts (a), (b) and (c) with the last part asking for the student's opinion.\n"
                    : "")
                + "Do not copy a real past-year question. Write it in " + (malay ? "Bahasa Melayu" : "English") + ".\n"
                + "Reply with only the question text, no title and no answer.";
        String text = ai.ask(request).trim();
        if (text.isEmpty()) {
            throw new AIServiceException("the AI returned an empty question.");
        }
        synchronized (this) {
            int minWords = subject.getCode().equals("BI") ? 200 : 300;
            EssayPrompt prompt = new EssayPrompt(store.nextEssayPromptId(), subject.getCode(),
                    malay ? "Soalan Latihan AI" : "AI practice question", minWords, 20,
                    user.getUsername(), "AI", text.replace("\r", ""));
            store.addEssayPrompt(prompt);
            return prompt;
        }
    }

    // =================================================================
    // Study methods: focus timer sessions
    // =================================================================

    /** Methods that can be logged by the focus timer. */
    public static final String[] STUDY_METHODS = {"POMODORO", "CUSTOM", "FEYNMAN", "BLURTING"};

    /** @return today's date as yyyy-MM-dd */
    public static String today() {
        return java.time.LocalDate.now().toString();
    }

    /** @return the date n days from today (negative for the past), as yyyy-MM-dd */
    public static String daysFromToday(int days) {
        return java.time.LocalDate.now().plusDays(days).toString();
    }

    /**
     * Saves a finished block of study time.
     *
     * @throws InvalidInputException if the method or number of minutes is not valid
     */
    public StudySession logStudySession(Student student, String subjectCode, String method, int minutes)
            throws InvalidInputException, RecordNotFoundException, StorageFullException {
        Subject subject = findSubjectOrThrow(subjectCode);
        String m = method == null ? "" : method.trim().toUpperCase();
        boolean known = false;
        for (int i = 0; i < STUDY_METHODS.length; i++) {
            if (STUDY_METHODS[i].equals(m)) {
                known = true;
            }
        }
        if (!known) {
            throw new InvalidInputException("unknown study method '" + method + "'.");
        }
        if (minutes < 1 || minutes > 720) {
            throw new InvalidInputException("a study session must be between 1 minute and 12 hours (720 minutes).");
        }
        String time = java.time.LocalTime.now().withSecond(0).withNano(0).toString();
        StudySession session = new StudySession(student.getUsername(), subject.getCode(), m, minutes, today(), time);
        store.addSession(session);
        return session;
    }

    /**
     * @param subjectCode subject, or null for all subjects
     * @param fromDate    first date to include (yyyy-MM-dd)
     * @return minutes studied from that date until today
     */
    public int minutesStudied(String username, String subjectCode, String fromDate) {
        StudySession[] list = store.getSessionsByUser(username);
        int total = 0;
        for (int i = 0; i < list.length; i++) {
            if (list[i].getDate().compareTo(fromDate) >= 0
                    && (subjectCode == null || list[i].getSubjectCode().equalsIgnoreCase(subjectCode))) {
                total += list[i].getMinutes();
            }
        }
        return total;
    }

    /** @return the date the subject was last studied with the timer, or "" if never */
    public String lastStudied(String username, String subjectCode) {
        StudySession[] list = store.getSessionsByUser(username);
        String last = "";
        for (int i = 0; i < list.length; i++) {
            if (list[i].getSubjectCode().equalsIgnoreCase(subjectCode) && list[i].getDate().compareTo(last) > 0) {
                last = list[i].getDate();
            }
        }
        return last;
    }

    /**
     * Study streak: number of days in a row with at least one session,
     * counting back from today (or from yesterday if nothing is logged today yet).
     */
    public int studyStreak(String username) {
        StudySession[] list = store.getSessionsByUser(username);
        int start = hasSessionOn(list, today()) ? 0 : 1;
        int streak = 0;
        for (int d = start; d < 3650; d++) {
            if (!hasSessionOn(list, daysFromToday(-d))) {
                break;
            }
            streak++;
        }
        return streak;
    }

    private static boolean hasSessionOn(StudySession[] list, String date) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].getDate().equals(date)) {
                return true;
            }
        }
        return false;
    }

    // =================================================================
    // Study methods: Feynman technique and active recall (blurting)
    // =================================================================

    /** Shortest explanation the AI will check, in words. */
    public static final int MIN_EXPLANATION_WORDS = 20;

    /** @throws InvalidInputException if the topic is empty or the explanation is too short */
    public void validateExplanation(String topic, String text) throws InvalidInputException {
        requireText(topic, "topic");
        int words = countWords(text);
        if (words < MIN_EXPLANATION_WORDS) {
            throw new InvalidInputException("write at least " + MIN_EXPLANATION_WORDS + " words (you wrote " + words + ").");
        }
    }

    /**
     * Feynman technique: the student explains a topic in simple words and the AI
     * finds gaps, mistakes and unexplained jargon.
     *
     * @param mode "FEYNMAN" (explain simply) or "BLURTING" (write everything remembered)
     * @throws AIServiceException if the AI is unavailable
     */
    public String checkExplanation(Subject subject, String topic, String text, String mode)
            throws InvalidInputException, AIServiceException {
        validateExplanation(topic, text);
        boolean malay = isMalaySubject(subject.getCode());
        String prompt;
        if ("BLURTING".equalsIgnoreCase(mode)) {
            prompt = "A Form 5 SPM student studying " + subject.getName() + " used active recall (blurting): "
                    + "they wrote down everything they remember about the topic \"" + topic.trim() + "\" without notes.\n"
                    + "Their notes:\n" + text.trim() + "\n\n"
                    + "1. List the key points of this topic for SPM (at most 8).\n"
                    + "2. Mark each one as REMEMBERED or MISSED based on the notes.\n"
                    + "3. Point out anything in the notes that is wrong.\n"
                    + "4. End with 'Score: x/y key points remembered' and one tip for the next recall session.\n";
        } else {
            prompt = "A Form 5 SPM student studying " + subject.getName() + " is using the Feynman technique: "
                    + "they explained the topic \"" + topic.trim() + "\" in simple words, as if teaching a younger student.\n"
                    + "Their explanation:\n" + text.trim() + "\n\n"
                    + "1. Give a clarity score out of 10.\n"
                    + "2. List any mistakes or misconceptions and correct them.\n"
                    + "3. List important ideas that are missing.\n"
                    + "4. Point out any jargon they used without explaining.\n"
                    + "5. Ask 2 follow-up questions that test deeper understanding.\n";
        }
        prompt += "Keep it under 250 words. " + (malay ? "Reply in Bahasa Melayu." : "Reply in English.");
        return ai.ask(prompt);
    }

    /** Offline fallback for the Feynman and blurting checks: a self-check list and related questions. */
    public String offlineExplanationHelp(Subject subject, String topic, String text, String mode) {
        int words = countWords(text);
        String help = "Self-check (AI unavailable):\n"
                + "- You wrote " + words + " words about \"" + topic.trim() + "\".\n";
        if ("BLURTING".equalsIgnoreCase(mode)) {
            help += "- Open your notes or textbook now and tick every point you remembered.\n"
                    + "- Write the points you missed in a different colour; recall them again tomorrow.\n";
        } else {
            help += "- Could a Form 1 student understand every sentence? Replace difficult words with simple ones.\n"
                    + "- Did you give an example or analogy? Add one if not.\n"
                    + "- Where did you get stuck? Re-read that part of your notes, then explain it again.\n";
        }
        return help + "\n" + offlineTutorHelp(subject, topic);
    }

    // =================================================================
    // Review my mistakes (spaced repetition, Leitner boxes)
    // =================================================================

    /** Most questions shown in one review session. */
    public static final int MAX_REVIEW_QUESTIONS = 20;

    /**
     * Creates review cards for wrong answers in past quizzes that do not have one yet.
     * Called before showing reviews so mistakes made before this feature existed count too.
     */
    public void syncReviewCards(String username) throws StorageFullException {
        QuizAttempt[] mine = store.getAttemptsByUser(username);
        boolean changed = false;
        for (int i = 0; i < mine.length; i++) {
            String ids = mine[i].getWrongQuestionIds();
            if (ids == null || ids.trim().isEmpty()) {
                continue;
            }
            String[] parts = ids.split(",");
            for (int j = 0; j < parts.length; j++) {
                String id = parts[j].trim();
                if (!id.isEmpty() && store.findQuestion(id) != null && store.findReviewCard(username, id) == null) {
                    store.addReviewCard(new ReviewCard(username, id, 1, today()));
                    changed = true;
                }
            }
        }
        if (changed) {
            store.saveReviewCards();
        }
    }

    /** Called after every normal quiz: wrong answers go (back) into box 1, ready to review today. */
    private void recordMistakes(String username, Question[] questions, char[] answers) throws StorageFullException {
        for (int i = 0; i < questions.length; i++) {
            if (questions[i].isCorrect(answers[i])) {
                continue;
            }
            ReviewCard card = store.findReviewCard(username, questions[i].getId());
            if (card == null) {
                store.addReviewCard(new ReviewCard(username, questions[i].getId(), 1, today()));
            } else {
                card.markWrong(today());
            }
        }
        store.saveReviewCards();
    }

    /**
     * @return {due today, still learning, mastered} card counts for a subject (or all subjects if code is empty)
     */
    public int[] reviewCounts(String username, String subjectCode) {
        ReviewCard[] cards = store.getReviewCardsByUser(username);
        int[] counts = new int[3];
        for (int i = 0; i < cards.length; i++) {
            Question q = store.findQuestion(cards[i].getQuestionId());
            if (q == null || (!subjectCode.isEmpty() && !q.getSubjectCode().equalsIgnoreCase(subjectCode))) {
                continue;
            }
            if (cards[i].isMastered()) {
                counts[2]++;
            } else if (cards[i].isDue(today())) {
                counts[0]++;
            } else {
                counts[1]++;
            }
        }
        return counts;
    }

    /**
     * Builds a review session from the student's due mistakes in one subject.
     *
     * @throws InvalidInputException if nothing is due
     */
    public Question[] startReview(Student student, String subjectCode)
            throws RecordNotFoundException, InvalidInputException, StorageFullException {
        Subject subject = findSubjectOrThrow(subjectCode);
        syncReviewCards(student.getUsername());
        ReviewCard[] cards = store.getReviewCardsByUser(student.getUsername());
        Question[] due = new Question[cards.length];
        int count = 0;
        for (int i = 0; i < cards.length; i++) {
            Question q = store.findQuestion(cards[i].getQuestionId());
            if (q != null && q.getSubjectCode().equalsIgnoreCase(subject.getCode()) && cards[i].isDue(today())) {
                due[count++] = q;
            }
        }
        if (count == 0) {
            throw new InvalidInputException("no " + subject.getName()
                    + " mistakes are due for review today. Take a quiz, or come back later.");
        }
        for (int i = count - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            Question temp = due[i];
            due[i] = due[j];
            due[j] = temp;
        }
        Question[] chosen = new Question[Math.min(count, MAX_REVIEW_QUESTIONS)];
        for (int i = 0; i < chosen.length; i++) {
            chosen[i] = due[i];
        }
        return chosen;
    }

    /**
     * Marks a review session: correct answers move up a box (reviewed later),
     * wrong answers go back to box 1 (reviewed tomorrow). Reviews are not
     * saved as quiz attempts, so they do not change the quiz averages.
     *
     * @return number of correct answers
     */
    public int submitReview(Student student, Question[] questions, char[] answers)
            throws InvalidInputException, StorageFullException {
        if (answers.length != questions.length) {
            throw new InvalidInputException("the number of answers does not match the number of questions.");
        }
        for (int i = 0; i < answers.length; i++) {
            if (Question.LETTERS.indexOf(answers[i]) < 0) {
                throw new InvalidInputException("question " + (i + 1) + " has not been answered.");
            }
        }
        int correct = 0;
        for (int i = 0; i < questions.length; i++) {
            ReviewCard card = store.findReviewCard(student.getUsername(), questions[i].getId());
            if (card == null) {
                card = new ReviewCard(student.getUsername(), questions[i].getId(), 1, today());
                store.addReviewCard(card);
            }
            if (questions[i].isCorrect(answers[i])) {
                correct++;
                card.markCorrect(daysFromToday(card.nextIntervalDays()));
            } else {
                card.markWrong(daysFromToday(1));
            }
        }
        store.saveReviewCards();
        return correct;
    }

    // =================================================================
    // Tutor view of essays
    // =================================================================

    /** @return essays written for the subjects this tutor owns, newest first */
    public EssaySubmission[] getEssaysForTutor(Tutor tutor) {
        Subject[] mine = store.getSubjectsByTutor(tutor.getUsername());
        String[] codes = new String[mine.length];
        for (int i = 0; i < mine.length; i++) {
            codes[i] = mine[i].getCode();
        }
        EssaySubmission[] list = store.getEssaySubmissionsBySubjects(codes, codes.length);
        EssaySubmission[] newest = new EssaySubmission[list.length];
        for (int i = 0; i < list.length; i++) {
            newest[i] = list[list.length - 1 - i];
        }
        return newest;
    }

    /**
     * A tutor gives their own mark and comment on an essay in a subject they own.
     *
     * @throws PermissionDeniedException if the tutor does not own the subject
     * @throws InvalidInputException     if the mark is out of range
     */
    public EssaySubmission reviewEssay(Tutor tutor, String submissionId, int score, String comment)
            throws RecordNotFoundException, PermissionDeniedException, InvalidInputException {
        EssaySubmission e = store.findEssaySubmission(submissionId.trim());
        if (e == null) {
            throw new RecordNotFoundException("essay '" + submissionId + "' does not exist.");
        }
        checkOwner(tutor, findSubjectOrThrow(e.getSubjectCode()));
        if (score < 0 || score > e.getMaxMarks()) {
            throw new InvalidInputException("the mark must be between 0 and " + e.getMaxMarks() + ".");
        }
        e.setTutorReview(score, comment == null ? "" : comment.trim());
        store.saveEssaySubmissions();
        return e;
    }

    // =================================================================
    // Countdowns
    // =================================================================

    /** Longest countdown name. */
    public static final int MAX_COUNTDOWN_TITLE = 60;

    /**
     * Adds a countdown to an event the student names.
     *
     * @param dateText date as yyyy-MM-dd
     * @throws InvalidInputException if the name is empty or the date is invalid or already past
     */
    public Countdown addCountdown(Student student, String title, String dateText)
            throws InvalidInputException, StorageFullException {
        requireText(title, "event name");
        String name = FileManager.clean(title);
        if (name.length() > MAX_COUNTDOWN_TITLE) {
            throw new InvalidInputException("the event name can be at most " + MAX_COUNTDOWN_TITLE + " characters.");
        }
        java.time.LocalDate date;
        try {
            date = java.time.LocalDate.parse(dateText == null ? "" : dateText.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new InvalidInputException("enter the date as YYYY-MM-DD, for example 2027-11-03.");
        }
        if (date.isBefore(java.time.LocalDate.now())) {
            throw new InvalidInputException("the date has already passed.");
        }
        Countdown c = new Countdown(store.nextCountdownId(), student.getUsername(), name, date.toString());
        store.addCountdown(c);
        return c;
    }

    /** @throws RecordNotFoundException if the student has no countdown with that ID */
    public void deleteCountdown(Student student, String id) throws RecordNotFoundException {
        if (!store.deleteCountdown(student.getUsername(), id == null ? "" : id.trim())) {
            throw new RecordNotFoundException("countdown '" + id + "' does not exist.");
        }
    }

    /** @return the student's countdowns, soonest first (insertion sort by date) */
    public Countdown[] getCountdowns(Student student) {
        Countdown[] list = store.getCountdownsByUser(student.getUsername());
        for (int i = 1; i < list.length; i++) {
            Countdown current = list[i];
            int j = i - 1;
            while (j >= 0 && list[j].getDate().compareTo(current.getDate()) > 0) {
                list[j + 1] = list[j];
                j--;
            }
            list[j + 1] = current;
        }
        return list;
    }

    /** @return days from today until the date (0 = today, negative = past) */
    public static long daysUntil(String date) {
        return java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), java.time.LocalDate.parse(date));
    }

    // =================================================================
    // Daily study goal (drives the golf putting animation)
    // =================================================================

    /** Daily goal used until the student sets their own. */
    public static final int DEFAULT_GOAL_MINUTES = 120;

    /** @return the student's daily study goal in minutes */
    public int getDailyGoal(String username) {
        int goal = store.getGoalMinutes(username);
        return goal < 0 ? DEFAULT_GOAL_MINUTES : goal;
    }

    /**
     * Sets how many minutes the student wants to study each day.
     *
     * @throws InvalidInputException if it is not between 1 minute and 12 hours
     */
    public void setDailyGoal(Student student, int minutes) throws InvalidInputException, StorageFullException {
        if (minutes < 1 || minutes > 720) {
            throw new InvalidInputException("the daily goal must be between 1 minute and 12 hours (720 minutes).");
        }
        store.setGoalMinutes(student.getUsername(), minutes);
    }

    // =================================================================
    // Helpers
    // =================================================================

    /**
     * @throws InvalidInputException if the text is null or blank
     */
    private static void requireText(String text, String fieldName) throws InvalidInputException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " cannot be empty.");
        }
    }
}
