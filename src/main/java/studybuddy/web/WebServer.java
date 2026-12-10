package studybuddy.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Executors;
import studybuddy.AIServiceException;
import studybuddy.AuthenticationException;
import studybuddy.Countdown;
import studybuddy.DataStore;
import studybuddy.EssayPrompt;
import studybuddy.EssaySubmission;
import studybuddy.InvalidInputException;
import studybuddy.PermissionDeniedException;
import studybuddy.Question;
import studybuddy.QuizAttempt;
import studybuddy.ReportGenerator;
import studybuddy.Student;
import studybuddy.StudyBuddyException;
import studybuddy.StudyPlan;
import studybuddy.StudySession;
import studybuddy.StudyService;
import studybuddy.Subject;
import studybuddy.Tutor;
import studybuddy.User;

/**
 * Web frontend connection: a small HTTP server (JDK built-in
 * com.sun.net.httpserver, no external libraries) that listens only on
 * localhost. It serves the HTML/CSS/JavaScript files in the "web" folder
 * and a JSON API under /api/. Every API call is handled by the same
 * StudyService backend used by the Swing and console versions.
 */
public class WebServer {

    /** Session cookie name. */
    private static final String COOKIE = "SB_SESSION";
    /** Login lock: 3 failed tries lock login for 15 seconds. */
    private static final int MAX_TRIES = 3;
    private static final long LOCK_MILLIS = 15000;

    private final StudyService service;
    private final DataStore store;
    private final SessionStore sessions = new SessionStore();
    private final File webRoot;
    private HttpServer server;
    private int port;

    /** Failed login counters per client address (parallel arrays). */
    private final String[] lockAddress = new String[50];
    private final int[] lockFails = new int[50];
    private final long[] lockUntil = new long[50];
    private int lockCount = 0;

    /**
     * @param service the shared backend
     * @param webRoot folder that holds index.html, app.css and app.js
     */
    public WebServer(StudyService service, File webRoot) {
        this.service = service;
        this.store = service.getStore();
        this.webRoot = webRoot;
    }

    /**
     * Starts the server on the first free port from {@code preferredPort}.
     *
     * @return the address, e.g. http://localhost:8080/
     * @throws IOException if no port could be opened
     */
    public String start(int preferredPort) throws IOException {
        IOException last = null;
        for (int p = preferredPort; p < preferredPort + 10; p++) {
            try {
                server = HttpServer.create(new InetSocketAddress("127.0.0.1", p), 0);
                port = p;
                break;
            } catch (BindException e) {
                last = e;
            }
        }
        if (server == null) {
            throw last;
        }
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        return "http://localhost:" + port + "/";
    }

    /** Stops the server. */
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // =================================================================
    // Request handling
    // =================================================================

    private void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                handleApi(ex, path);
            } else {
                serveStatic(ex, path);
            }
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, "application/json; charset=utf-8",
                    Json.obj("ok", "false", "error", Json.str("ServerError"), "message", Json.str(String.valueOf(e))));
        } finally {
            ex.close();
        }
    }

    private void handleApi(HttpExchange ex, String path) throws IOException {
        String method = ex.getRequestMethod();
        boolean post = method.equals("POST");
        if (post && !"1".equals(ex.getRequestHeaders().getFirst("X-StudyBuddy"))) {
            // Browsers cannot add this header from another website's form (simple CSRF protection).
            send(ex, 403, "application/json; charset=utf-8",
                    Json.obj("ok", "false", "error", Json.str("Forbidden"), "message", Json.str("missing header.")));
            return;
        }
        Params params = post ? new Params(readBody(ex)) : new Params(ex.getRequestURI().getRawQuery());
        SessionStore.Session session = sessions.find(readCookie(ex));

        String json;
        try {
            if (isAIRoute(path)) {
                json = route(ex, path, params, session); // slow network call: not locked
            } else {
                synchronized (service) {
                    json = route(ex, path, params, session);
                }
            }
        } catch (StudyBuddyException e) {
            // Every custom exception is reported to the page by its class name.
            json = Json.obj("ok", "false", "error", Json.str(e.getClass().getSimpleName()),
                    "message", Json.str(e.getMessage()));
        }
        send(ex, 200, "application/json; charset=utf-8", json);
    }

    private static boolean isAIRoute(String path) {
        return path.equals("/api/quiz/explain") || path.equals("/api/ai/tutor")
                || path.equals("/api/plan/generate") || path.equals("/api/ai/generate")
                || path.equals("/api/essay/submit") || path.equals("/api/essay/generate")
                || path.equals("/api/study/check");
    }

    /** Calls the right backend method for each URL and returns the JSON reply. */
    private String route(HttpExchange ex, String path, Params p, SessionStore.Session s) throws StudyBuddyException {
        switch (path) {
            // ---------- general
            case "/api/status":
                return ok("aiConfigured", Json.bool(service.getAI().isConfigured()),
                        "model", Json.str(service.getAI().getModel()),
                        "user", s == null ? "null" : userJson(s.user));
            case "/api/login":
                return login(ex, p);
            case "/api/register":
                return register(p);
            case "/api/logout":
                if (s != null) {
                    sessions.remove(s.token);
                }
                service.logout();
                ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
                return ok();
            case "/api/password":
                requireLogin(s);
                service.changePassword(s.user, p.get("current"), p.get("password"), p.get("confirm"));
                return ok("message", Json.str("Password changed."));
            case "/api/subjects":
                requireLogin(s);
                return ok("subjects", subjectsJson(store.getAllSubjects()));

            // ---------- student
            case "/api/student/dashboard":
                return studentDashboard(student(s));
            case "/api/quiz/start":
                return quizStart(s, student(s), p);
            case "/api/quiz/submit":
                return quizSubmit(s, student(s), p);
            case "/api/quiz/explain":
                return quizExplain(s, student(s));
            case "/api/student/history":
                return history(student(s));
            case "/api/review/summary":
                return reviewSummary(student(s));
            case "/api/review/start":
                return reviewStart(s, student(s), p);
            case "/api/study/summary":
                return studySummary(student(s));
            case "/api/study/log": {
                StudySession ss = service.logStudySession(student(s), p.get("code"), p.get("method"), p.getInt("minutes", 0));
                return ok("message", Json.str(ss.getMinutes() + " min saved."));
            }
            case "/api/study/goal":
                service.setDailyGoal(student(s), p.getInt("minutes", 0));
                return ok("message", Json.str("Daily goal set to " + p.getInt("minutes", 0) + (p.getInt("minutes", 0) == 1 ? " minute." : " minutes.")));
            case "/api/study/check":
                return studyCheck(student(s), p);
            case "/api/countdown/list":
                return ok("countdowns", countdownsJson(student(s)));
            case "/api/countdown/add": {
                Countdown c = service.addCountdown(student(s), p.get("title"), p.get("date"));
                return ok("message", Json.str("Countdown to '" + c.getTitle() + "' added."), "countdowns", countdownsJson(student(s)));
            }
            case "/api/countdown/delete":
                service.deleteCountdown(student(s), p.get("id"));
                return ok("countdowns", countdownsJson(student(s)));
            case "/api/essay/prompts":
                student(s);
                return essayPrompts(p);
            case "/api/essay/submit":
                return essaySubmit(student(s), p);
            case "/api/essay/generate":
                return essayGenerate(student(s), p);
            case "/api/essay/history":
                return essayHistory(student(s));
            case "/api/ai/tutor":
                return askTutor(student(s), s, p);
            case "/api/plan/generate":
                return planGenerate(student(s), p);
            case "/api/plan/save": {
                Student st = student(s);
                String source = p.get("source").equals("AI") ? "AI" : "OFFLINE";
                StudyPlan plan = service.savePlan(st, p.getInt("days", 0), source, p.get("text"));
                return ok("message", Json.str("Study plan saved (" + plan.getCreatedAt() + ")."));
            }
            case "/api/plans":
                return plans(student(s));
            case "/api/report/student": {
                Student st = student(s);
                String report = ReportGenerator.buildStudentReport(store, st);
                String file = ReportGenerator.saveReport("progress_" + st.getUsername(), report);
                return ok("text", Json.str(report), "file", Json.str(file));
            }

            // ---------- tutor
            case "/api/tutor/subjects":
                return ok("subjects", subjectsJson(store.getSubjectsByTutor(tutor(s).getUsername())));
            case "/api/tutor/subject/add": {
                Subject sub = service.addSubject(tutor(s), p.get("code"), p.get("name"), p.get("description"));
                return ok("message", Json.str("Subject " + sub.getCode() + " added."));
            }
            case "/api/tutor/questions":
                return tutorQuestions(tutor(s), p);
            case "/api/question/add": {
                String answer = p.get("answer").trim();
                Question q = service.addQuestion(tutor(s), p.get("code"), p.get("text"), p.get("a"), p.get("b"),
                        p.get("c"), p.get("d"), answer.isEmpty() ? ' ' : Character.toUpperCase(answer.charAt(0)),
                        p.get("difficulty"), "MANUAL");
                return ok("message", Json.str("Question " + q.getId() + " added."));
            }
            case "/api/question/delete":
                service.deleteQuestion(tutor(s), p.get("id"));
                return ok("message", Json.str("Question " + p.get("id") + " deleted."));
            case "/api/ai/generate":
                return generate(s, tutor(s), p);
            case "/api/ai/accept":
                return acceptDrafts(s, tutor(s), p);
            case "/api/tutor/essays":
                return tutorEssays(tutor(s));
            case "/api/tutor/essay/review": {
                EssaySubmission e = service.reviewEssay(tutor(s), p.get("id"), p.getInt("score", -1), p.get("comment"));
                return ok("message", Json.str("Your mark for essay " + e.getId() + " was saved."));
            }
            case "/api/report/class": {
                Tutor t = tutor(s);
                String report = ReportGenerator.buildClassReport(store, t);
                String file = ReportGenerator.saveReport("class_" + t.getUsername(), report);
                return ok("text", Json.str(report), "file", Json.str(file));
            }

            // ---------- admin
            case "/api/admin/users":
                admin(s);
                return adminUsers();
            case "/api/admin/user/create": {
                admin(s);
                User u = service.createUser(p.get("role"), p.get("username"), p.get("password"),
                        p.get("fullName"), p.get("extra"));
                return ok("message", Json.str(u.getRole() + " account '" + u.getUsername() + "' created."));
            }
            case "/api/admin/user/delete":
                service.deleteUser(admin(s), p.get("username"));
                sessions.removeUser(p.get("username"));
                return ok("message", Json.str("User '" + p.get("username") + "' deleted."));
            case "/api/admin/user/reset":
                admin(s);
                service.resetPassword(p.get("username"), p.get("password"));
                return ok("message", Json.str("Password for '" + p.get("username") + "' reset."));
            case "/api/admin/subjects":
                admin(s);
                return adminSubjects();
            case "/api/admin/subject/reassign":
                admin(s);
                service.reassignSubject(p.get("code"), p.get("tutor"));
                return ok("message", Json.str("Subject " + p.get("code").toUpperCase() + " reassigned."));
            case "/api/admin/subject/delete":
                admin(s);
                service.deleteSubject(p.get("code"));
                return ok("message", Json.str("Subject " + p.get("code").toUpperCase() + " and its questions deleted."));
            case "/api/report/system": {
                admin(s);
                String report = ReportGenerator.buildSystemReport(store);
                String file = ReportGenerator.saveReport("system", report);
                return ok("text", Json.str(report), "file", Json.str(file));
            }
            case "/api/admin/ailog":
                admin(s);
                return ok("text", Json.str(ReportGenerator.readRecentAILog(200)));
            default:
                throw new InvalidInputException("unknown request " + path);
        }
    }

    // =================================================================
    // Accounts
    // =================================================================

    private String login(HttpExchange ex, Params p) throws AuthenticationException {
        String address = visitorAddress(ex);
        int slot = lockSlot(address);
        long now = System.currentTimeMillis();
        if (lockUntil[slot] > now) {
            long seconds = (lockUntil[slot] - now + 999) / 1000;
            throw new AuthenticationException("too many failed attempts. Try again in " + seconds + " s.");
        }
        try {
            User user = service.login(p.get("username"), p.get("password"));
            lockFails[slot] = 0;
            SessionStore.Session session = sessions.create(user);
            ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + session.token + "; Path=/; HttpOnly; SameSite=Strict");
            return ok("user", userJson(user));
        } catch (AuthenticationException e) {
            lockFails[slot]++;
            if (lockFails[slot] >= MAX_TRIES) {
                lockFails[slot] = 0;
                lockUntil[slot] = now + LOCK_MILLIS;
                throw new AuthenticationException(e.getMessage() + " Login locked for 15 s after 3 failed attempts.");
            }
            throw new AuthenticationException(e.getMessage() + " (" + (MAX_TRIES - lockFails[slot]) + " tries left)");
        }
    }

    /**
     * The address used for the login lockout. Behind a Cloudflare tunnel every request arrives
     * from this computer (127.0.0.1), so the visitor's real address is read from the
     * CF-Connecting-IP header that Cloudflare adds. The header is trusted only on
     * loopback connections, because only the local tunnel program can send those.
     */
    private static String visitorAddress(HttpExchange ex) {
        java.net.InetAddress remote = ex.getRemoteAddress().getAddress();
        String forwarded = ex.getRequestHeaders().getFirst("CF-Connecting-IP");
        if (remote.isLoopbackAddress() && forwarded != null && !forwarded.isBlank()) {
            return forwarded.trim();
        }
        return remote.getHostAddress();
    }

    private int lockSlot(String address) {
        for (int i = 0; i < lockCount; i++) {
            if (lockAddress[i].equals(address)) {
                return i;
            }
        }
        if (lockCount == lockAddress.length) {
            return 0; // reuse the first slot when full
        }
        lockAddress[lockCount] = address;
        return lockCount++;
    }

    private String register(Params p) throws StudyBuddyException {
        if (!p.get("password").equals(p.get("confirm"))) {
            throw new InvalidInputException("the two passwords do not match.");
        }
        Student st = service.registerStudent(p.get("username"), p.get("password"), p.get("fullName"), p.get("programme"));
        return ok("message", Json.str("Account '" + st.getUsername() + "' created. You can log in now."));
    }

    private static void requireLogin(SessionStore.Session s) throws AuthenticationException {
        if (s == null) {
            throw new AuthenticationException("please log in first.");
        }
    }

    private static Student student(SessionStore.Session s) throws StudyBuddyException {
        requireLogin(s);
        if (!(s.user instanceof Student)) {
            throw new PermissionDeniedException("this feature is only for students.");
        }
        return (Student) s.user;
    }

    private static Tutor tutor(SessionStore.Session s) throws StudyBuddyException {
        requireLogin(s);
        if (!(s.user instanceof Tutor)) {
            throw new PermissionDeniedException("this feature is only for tutors.");
        }
        return (Tutor) s.user;
    }

    private static User admin(SessionStore.Session s) throws StudyBuddyException {
        requireLogin(s);
        if (!s.user.getRole().equals("ADMIN")) {
            throw new PermissionDeniedException("this feature is only for admins.");
        }
        return s.user;
    }

    // =================================================================
    // Student features
    // =================================================================

    private String studentDashboard(Student st) throws StudyBuddyException {
        service.syncReviewCards(st.getUsername());
        int[] reviews = service.reviewCounts(st.getUsername(), "");
        QuizAttempt[] mine = store.getAttemptsByUser(st.getUsername());
        int score = 0;
        int total = 0;
        for (int i = 0; i < mine.length; i++) {
            score += mine[i].getScore();
            total += mine[i].getTotal();
        }
        Subject[] subjects = store.getAllSubjects();
        String[] progress = new String[subjects.length];
        for (int i = 0; i < subjects.length; i++) {
            String code = subjects[i].getCode();
            progress[i] = Json.obj("code", Json.str(code), "name", Json.str(subjects[i].getName()),
                    "average", Json.num(Math.round(store.getAveragePercent(st.getUsername(), code))),
                    "attempts", Json.num(store.countAttempts(st.getUsername(), code)));
        }
        String[] recent = new String[Math.min(5, mine.length)];
        for (int i = 0; i < recent.length; i++) {
            recent[i] = attemptJson(mine[mine.length - 1 - i]);
        }
        return ok("attempts", Json.num(mine.length),
                "average", Json.num(total == 0 ? -1 : Math.round(score * 100.0 / total)),
                "subjects", Json.arr(progress, progress.length),
                "recent", Json.arr(recent, recent.length),
                "leaderboard", leaderboard(),
                "countdowns", countdownsJson(st), "dueReviews", Json.num(reviews[0]),
                "studyToday", Json.num(service.minutesStudied(st.getUsername(), null, StudyService.today())),
                "studyWeek", Json.num(service.minutesStudied(st.getUsername(), null, StudyService.daysFromToday(-6))),
                "streak", Json.num(service.studyStreak(st.getUsername())),
                "goal", Json.num(service.getDailyGoal(st.getUsername())));
    }

    /** Students ranked by overall percentage (bubble sort on parallel arrays). */
    private String leaderboard() {
        String[] names = new String[store.getUserCount()];
        double[] percent = new double[names.length];
        int[] attempts = new int[names.length];
        int n = 0;
        for (int i = 0; i < store.getUserCount(); i++) {
            User u = store.getUser(i);
            if (!(u instanceof Student)) {
                continue;
            }
            QuizAttempt[] list = store.getAttemptsByUser(u.getUsername());
            if (list.length == 0) {
                continue;
            }
            int score = 0;
            int total = 0;
            for (int j = 0; j < list.length; j++) {
                score += list[j].getScore();
                total += list[j].getTotal();
            }
            names[n] = u.getFullName();
            percent[n] = score * 100.0 / total;
            attempts[n] = list.length;
            n++;
        }
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - 1 - i; j++) {
                if (percent[j] < percent[j + 1]) {
                    double tp = percent[j];
                    percent[j] = percent[j + 1];
                    percent[j + 1] = tp;
                    String tn = names[j];
                    names[j] = names[j + 1];
                    names[j + 1] = tn;
                    int ta = attempts[j];
                    attempts[j] = attempts[j + 1];
                    attempts[j + 1] = ta;
                }
            }
        }
        int shown = Math.min(n, 10);
        String[] rows = new String[shown];
        for (int i = 0; i < shown; i++) {
            rows[i] = Json.obj("name", Json.str(names[i]), "average", Json.num(Math.round(percent[i])),
                    "attempts", Json.num(attempts[i]));
        }
        return Json.arr(rows, shown);
    }

    private String quizStart(SessionStore.Session s, Student st, Params p) throws StudyBuddyException {
        Subject subject = service.findSubjectOrThrow(p.get("code"));
        boolean spm = p.get("mode").equals("spm");
        Question[] quiz;
        if (spm) {
            quiz = service.startSpmPaper(subject.getCode());
        } else {
            int count = p.getInt("count", -1);
            if (count < 0) {
                throw new InvalidInputException("number of questions must be a whole number.");
            }
            quiz = service.startQuiz(subject.getCode(), count);
        }
        s.quiz = quiz;
        s.quizSubject = subject.getCode();
        s.quizTimed = spm;
        s.quizReview = false;
        s.answers = null;
        String[] items = new String[quiz.length];
        for (int i = 0; i < quiz.length; i++) {
            items[i] = questionJson(quiz[i], false);
        }
        return ok("subject", Json.str(subject.getName()), "spm", Json.bool(spm),
                "minutes", Json.num(spm ? StudyService.spmPaperMinutes(subject.getCode()) : 0),
                "questions", Json.arr(items, items.length));
    }

    private String quizSubmit(SessionStore.Session s, Student st, Params p) throws StudyBuddyException {
        if (s.quiz == null) {
            throw new InvalidInputException("there is no quiz in progress.");
        }
        String[] parts = p.get("answers").split(",", -1);
        char[] answers = new char[s.quiz.length];
        for (int i = 0; i < answers.length; i++) {
            String a = i < parts.length ? parts[i].trim().toUpperCase() : "";
            answers[i] = a.length() == 1 ? a.charAt(0) : ' ';
        }
        int score;
        String feedback;
        if (s.quizReview) {
            score = service.submitReview(st, s.quiz, answers);
            feedback = "Review saved. Questions you got right come back in a few days; wrong ones come back tomorrow.";
        } else {
            QuizAttempt attempt = service.submitQuiz(st, s.quizSubject, s.quiz, answers, s.quizTimed);
            score = attempt.getScore();
            feedback = StudyService.getFeedback(attempt.getPercentage());
        }
        s.answers = answers;
        String[] review = new String[s.quiz.length];
        for (int i = 0; i < s.quiz.length; i++) {
            Question q = s.quiz[i];
            review[i] = Json.obj("text", Json.str(q.getText()),
                    "yours", Json.str(answers[i] == ' ' ? "(no answer)" : answers[i] + ") " + q.getOption(answers[i])),
                    "correct", Json.str(q.getAnswer() + ") " + q.getOption(q.getAnswer())),
                    "ok", Json.bool(q.isCorrect(answers[i])));
        }
        return ok("score", Json.num(score), "total", Json.num(s.quiz.length),
                "percent", Json.num(Math.round(score * 100.0 / s.quiz.length)),
                "feedback", Json.str(feedback), "review", Json.arr(review, review.length));
    }

    // ---------- review my mistakes

    private String reviewSummary(Student st) throws StudyBuddyException {
        service.syncReviewCards(st.getUsername());
        Subject[] subjects = store.getAllSubjects();
        String[] rows = new String[subjects.length];
        for (int i = 0; i < subjects.length; i++) {
            int[] c = service.reviewCounts(st.getUsername(), subjects[i].getCode());
            rows[i] = Json.obj("code", Json.str(subjects[i].getCode()), "name", Json.str(subjects[i].getName()),
                    "due", Json.num(c[0]), "learning", Json.num(c[1]), "mastered", Json.num(c[2]));
        }
        return ok("subjects", Json.arr(rows, rows.length));
    }

    private String reviewStart(SessionStore.Session s, Student st, Params p) throws StudyBuddyException {
        Subject subject = service.findSubjectOrThrow(p.get("code"));
        Question[] quiz = service.startReview(st, subject.getCode());
        s.quiz = quiz;
        s.quizSubject = subject.getCode();
        s.quizTimed = false;
        s.quizReview = true;
        s.answers = null;
        String[] items = new String[quiz.length];
        for (int i = 0; i < quiz.length; i++) {
            items[i] = questionJson(quiz[i], false);
        }
        return ok("subject", Json.str(subject.getName() + " – mistake review"), "spm", "false", "minutes", "0",
                "questions", Json.arr(items, items.length));
    }

    // ---------- study methods

    private String studySummary(Student st) {
        String user = st.getUsername();
        String weekStart = StudyService.daysFromToday(-6);
        Subject[] subjects = store.getAllSubjects();
        String[] rows = new String[subjects.length];
        for (int i = 0; i < subjects.length; i++) {
            String code = subjects[i].getCode();
            rows[i] = Json.obj("code", Json.str(code), "name", Json.str(subjects[i].getName()),
                    "week", Json.num(service.minutesStudied(user, code, weekStart)),
                    "total", Json.num(service.minutesStudied(user, code, "0000-00-00")),
                    "last", Json.str(service.lastStudied(user, code)));
        }
        StudySession[] list = store.getSessionsByUser(user);
        String[] recent = new String[Math.min(10, list.length)];
        for (int i = 0; i < recent.length; i++) {
            StudySession ss = list[list.length - 1 - i];
            Subject sub = store.findSubject(ss.getSubjectCode());
            recent[i] = Json.obj("date", Json.str(ss.getDate() + " " + ss.getTime()),
                    "subject", Json.str(sub == null ? ss.getSubjectCode() : sub.getName()),
                    "method", Json.str(ss.getMethod()), "minutes", Json.num(ss.getMinutes()));
        }
        return ok("goal", Json.num(service.getDailyGoal(user)),
                "today", Json.num(service.minutesStudied(user, null, StudyService.today())),
                "week", Json.num(service.minutesStudied(user, null, weekStart)),
                "streak", Json.num(service.studyStreak(user)),
                "subjects", Json.arr(rows, rows.length), "recent", Json.arr(recent, recent.length));
    }

    /** AI route: Feynman or blurting check. */
    private String studyCheck(Student st, Params p) throws StudyBuddyException {
        Subject subject;
        synchronized (service) {
            subject = service.findSubjectOrThrow(p.get("code"));
        }
        String mode = p.get("mode").equalsIgnoreCase("BLURTING") ? "BLURTING" : "FEYNMAN";
        try {
            return ok("ai", "true", "text", Json.str(service.checkExplanation(subject, p.get("topic"), p.get("text"), mode)));
        } catch (AIServiceException e) {
            synchronized (service) {
                return ok("ai", "false", "warning", Json.str(errorText(e)),
                        "text", Json.str(service.offlineExplanationHelp(subject, p.get("topic"), p.get("text"), mode)));
            }
        }
    }

    // ---------- countdowns

    private String countdownsJson(Student st) {
        Countdown[] list = service.getCountdowns(st);
        String[] rows = new String[list.length];
        for (int i = 0; i < list.length; i++) {
            rows[i] = Json.obj("id", Json.str(list[i].getId()), "title", Json.str(list[i].getTitle()),
                    "date", Json.str(list[i].getDate()), "days", Json.num(StudyService.daysUntil(list[i].getDate())));
        }
        return Json.arr(rows, rows.length);
    }

    // ---------- tutor: student essays

    private String tutorEssays(Tutor t) {
        EssaySubmission[] list = service.getEssaysForTutor(t);
        String[] rows = new String[list.length];
        for (int i = 0; i < list.length; i++) {
            User u = store.findUser(list[i].getUsername());
            rows[i] = Json.obj("student", Json.str(u == null ? list[i].getUsername() : u.getFullName()),
                    "essay", essayJson(list[i]));
        }
        return ok("essays", Json.arr(rows, rows.length));
    }


    private String quizExplain(SessionStore.Session s, Student st) throws StudyBuddyException {
        if (s.quiz == null || s.answers == null) {
            throw new InvalidInputException("submit a quiz first.");
        }
        Subject subject = service.findSubjectOrThrow(s.quizSubject);
        try {
            return ok("ai", "true", "text", Json.str(service.explainMistakes(subject, s.quiz, s.answers)));
        } catch (AIServiceException e) {
            return ok("ai", "false", "warning", Json.str(errorText(e)),
                    "text", Json.str(service.offlineMistakeSummary(s.quiz, s.answers)));
        }
    }

    // ---------- essay practice

    private String essayPromptJson(EssayPrompt e) {
        return Json.obj("id", Json.str(e.getId()), "subject", Json.str(e.getSubjectCode()), "type", Json.str(e.getType()),
                "minWords", Json.num(e.getMinWords()), "maxMarks", Json.num(e.getMaxMarks()),
                "source", Json.str(e.getSource()), "text", Json.str(e.getText()));
    }

    private String essayPrompts(Params p) throws StudyBuddyException {
        EssayPrompt[] prompts = service.getEssayPrompts(p.get("code"));
        String[] rows = new String[prompts.length];
        for (int i = 0; i < prompts.length; i++) {
            rows[i] = essayPromptJson(prompts[i]);
        }
        String[] subjects = StudyService.ESSAY_SUBJECTS;
        return ok("prompts", Json.arr(rows, rows.length), "essaySubjects", Json.strings(subjects));
    }

    /** AI route: runs without the global lock; StudyService locks only while saving. */
    private String essaySubmit(Student st, Params p) throws StudyBuddyException {
        EssaySubmission e = service.submitEssay(st, p.get("id"), p.get("essay"));
        return ok("ai", Json.bool(e.getSource().equals("AI")), "submission", essayJson(e));
    }

    /** AI route: asks the AI for a new essay question. */
    private String essayGenerate(Student st, Params p) throws StudyBuddyException {
        EssayPrompt prompt = service.generateEssayPrompt(st, p.get("code"));
        return ok("prompt", essayPromptJson(prompt));
    }

    private String essayHistory(Student st) {
        EssaySubmission[] mine = store.getEssaySubmissionsByUser(st.getUsername());
        String[] rows = new String[mine.length];
        for (int i = 0; i < mine.length; i++) {
            rows[i] = essayJson(mine[mine.length - 1 - i]); // newest first
        }
        return ok("essays", Json.arr(rows, rows.length));
    }

    private String essayJson(EssaySubmission e) {
        Subject sub = store.findSubject(e.getSubjectCode());
        EssayPrompt prompt = store.findEssayPrompt(e.getPromptId());
        return Json.obj("id", Json.str(e.getId()), "date", Json.str(e.getDateTime()),
                "subject", Json.str(e.getSubjectCode()),
                "subjectName", Json.str(sub == null ? e.getSubjectCode() : sub.getName()),
                "promptId", Json.str(e.getPromptId()),
                "prompt", Json.str(prompt == null ? "(question deleted)" : prompt.getText()),
                "words", Json.num(e.getWordCount()), "score", Json.num(e.getScore()),
                "maxMarks", Json.num(e.getMaxMarks()), "percent", Json.num(Math.round(e.getPercentage())),
                "source", Json.str(e.getSource()), "essay", Json.str(e.getEssay()),
                "feedback", Json.str(e.getFeedback()),
                "tutorScore", Json.num(e.getTutorScore()), "tutorComment", Json.str(e.getTutorComment()));
    }

    private String history(Student st) {
        QuizAttempt[] mine = store.getAttemptsByUser(st.getUsername());
        String[] rows = new String[mine.length];
        for (int i = 0; i < mine.length; i++) {
            rows[i] = attemptJson(mine[mine.length - 1 - i]); // newest first
        }
        return ok("attempts", Json.arr(rows, rows.length));
    }

       private String askTutor(Student st, SessionStore.Session s, Params p) throws StudyBuddyException {
        String code = p.get("code");
        Subject subject = code.isEmpty() ? null : service.findSubjectOrThrow(code);
        String question = p.get("question");
        if (p.get("fresh").equals("true")) {
            s.chatCount = 0;
        }
        String history = "";
        for (int i = 0; i < s.chatCount; i++) {
            history += s.chat[i] + "\n";
        }
        try {
            String reply = service.askTutor(subject, question, history);
            s.addChat("Student: " + question);
            s.addChat("Tutor: " + reply);
            return ok("ai", "true", "text", Json.str(reply));
        } catch (AIServiceException e) {
            return ok("ai", "false", "warning", Json.str(errorText(e)),
                    "text", Json.str(service.offlineTutorHelp(subject, question)));
        }
    }


    private String planGenerate(Student st, Params p) throws StudyBuddyException {
        int days = p.getInt("days", 0);
        int hours = p.getInt("hours", 0);
        try {
            return ok("ai", "true", "source", Json.str("AI"), "days", Json.num(days),
                    "text", Json.str(service.studyPlanAI(st, days, hours, p.get("goal"))));
        } catch (AIServiceException e) {
            return ok("ai", "false", "source", Json.str("OFFLINE"), "days", Json.num(days),
                    "warning", Json.str(errorText(e)), "text", Json.str(service.studyPlanOffline(st, days, hours)));
        }
    }

    private String plans(Student st) {
        StudyPlan[] list = store.getPlansByUser(st.getUsername());
        String[] rows = new String[list.length];
        for (int i = 0; i < list.length; i++) {
            StudyPlan plan = list[list.length - 1 - i];
            rows[i] = Json.obj("createdAt", Json.str(plan.getCreatedAt()), "source", Json.str(plan.getSource()),
                    "days", Json.num(plan.getDays()), "text", Json.str(plan.getPlanText()));
        }
        return ok("plans", Json.arr(rows, rows.length));
    }

    // =================================================================
    // Tutor features
    // =================================================================

    private String tutorQuestions(Tutor t, Params p) {
        String code = p.get("code").trim().toUpperCase();
        String keyword = p.get("q").trim().toLowerCase();
        String[] rows = new String[store.getQuestionCount()];
        int n = 0;
        for (int i = 0; i < store.getQuestionCount(); i++) {
            Question q = store.getQuestion(i);
            Subject sub = store.findSubject(q.getSubjectCode());
            if (sub == null || !sub.getTutorUsername().equalsIgnoreCase(t.getUsername())) {
                continue;
            }
            if (!code.isEmpty() && !q.getSubjectCode().equalsIgnoreCase(code)) {
                continue;
            }
            if (!keyword.isEmpty() && !q.getText().toLowerCase().contains(keyword)) {
                continue;
            }
            rows[n++] = questionJson(q, true);
        }
        return ok("questions", Json.arr(rows, n));
    }

    private String generate(SessionStore.Session s, Tutor t, Params p) throws StudyBuddyException {
        Question[] drafts = service.generateQuestionsAI(t, p.get("code"), p.get("topic"), p.getInt("count", 0),
                p.get("difficulty").toUpperCase());
        s.drafts = drafts;
        String[] items = new String[drafts.length];
        for (int i = 0; i < drafts.length; i++) {
            items[i] = questionJson(drafts[i], true);
        }
        return ok("drafts", Json.arr(items, items.length));
    }

    private String acceptDrafts(SessionStore.Session s, Tutor t, Params p) throws StudyBuddyException {
        if (s.drafts == null) {
            throw new InvalidInputException("generate some questions first.");
        }
        String[] picks = p.get("indexes").split(",");
        int added = 0;
        for (int i = 0; i < picks.length; i++) {
            int index;
            try {
                index = Integer.parseInt(picks[i].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            if (index >= 0 && index < s.drafts.length && s.drafts[index] != null) {
                service.addDraftQuestion(t, s.drafts[index]);
                s.drafts[index] = null; // cannot be added twice
                added++;
            }
        }
        if (added == 0) {
            throw new InvalidInputException("tick at least one question to add.");
        }
        return ok("message", Json.str(added + " AI-generated question(s) added to the question bank."));
    }

    // =================================================================
    // Admin features
    // =================================================================

    private String adminUsers() {
        String[] rows = new String[store.getUserCount()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = userJson(store.getUser(i));
        }
        return ok("users", Json.arr(rows, rows.length));
    }

    private String adminSubjects() {
        Tutor[] tutors = service.getAllTutors();
        String[] tutorRows = new String[tutors.length];
        for (int i = 0; i < tutors.length; i++) {
            tutorRows[i] = Json.obj("username", Json.str(tutors[i].getUsername()),
                    "fullName", Json.str(tutors[i].getFullName()));
        }
        return ok("subjects", subjectsJson(store.getAllSubjects()), "tutors", Json.arr(tutorRows, tutorRows.length));
    }

    // =================================================================
    // JSON helpers
    // =================================================================

    private static String ok(String... keysAndValues) {
        String[] all = new String[keysAndValues.length + 2];
        all[0] = "ok";
        all[1] = "true";
        for (int i = 0; i < keysAndValues.length; i++) {
            all[i + 2] = keysAndValues[i];
        }
        return Json.obj(all);
    }

    private static String errorText(StudyBuddyException e) {
        return e.getClass().getSimpleName() + ": " + e.getMessage();
    }

    /** Polymorphism: role, details and menu come from the User subclass. */
    private static String userJson(User u) {
        return Json.obj("username", Json.str(u.getUsername()), "fullName", Json.str(u.getFullName()),
                "role", Json.str(u.getRole()), "details", Json.str(u.getDetails()),
                "summary", Json.str(u.getProfileSummary()), "features", Json.strings(u.getFeatureList()));
    }

    private String subjectsJson(Subject[] subjects) {
        String[] rows = new String[subjects.length];
        for (int i = 0; i < subjects.length; i++) {
            Subject sub = subjects[i];
            User owner = store.findUser(sub.getTutorUsername());
            rows[i] = Json.obj("code", Json.str(sub.getCode()), "name", Json.str(sub.getName()),
                    "description", Json.str(sub.getDescription()), "tutor", Json.str(sub.getTutorUsername()),
                    "tutorName", Json.str(owner == null ? sub.getTutorUsername() : owner.getFullName()),
                    "questions", Json.num(store.countQuestions(sub.getCode())));
        }
        return Json.arr(rows, rows.length);
    }

    private static String questionJson(Question q, boolean withAnswer) {
        return Json.obj("id", Json.str(q.getId()), "subject", Json.str(q.getSubjectCode()),
                "text", Json.str(q.getText()),
                "options", Json.strings(new String[]{q.getOption('A'), q.getOption('B'), q.getOption('C'), q.getOption('D')}),
                "difficulty", Json.str(q.getDifficulty()), "source", Json.str(q.getSource()),
                "answer", withAnswer ? Json.str(String.valueOf(q.getAnswer())) : "null");
    }

    private String attemptJson(QuizAttempt a) {
        Subject sub = store.findSubject(a.getSubjectCode());
        return Json.obj("id", Json.str(a.getId()), "subject", Json.str(a.getSubjectCode()),
                "subjectName", Json.str(sub == null ? a.getSubjectCode() : sub.getName()),
                "score", Json.num(a.getScore()), "total", Json.num(a.getTotal()),
                "percent", Json.num(Math.round(a.getPercentage())), "date", Json.str(a.getDateTime()));
    }

    // =================================================================
    // HTTP helpers
    // =================================================================

    private void serveStatic(HttpExchange ex, String path) throws IOException {
        if (path.equals("/")) {
            path = "/index.html";
        }
        File root = webRoot.getCanonicalFile();
        File file = new File(root, path).getCanonicalFile();
        if (!file.getPath().startsWith(root.getPath() + File.separator) || !file.isFile()) {
            send(ex, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        String name = file.getName();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                : name.endsWith(".svg") ? "image/svg+xml"
                : name.endsWith(".png") ? "image/png"
                : "application/octet-stream";
        byte[] bytes = Files.readAllBytes(file.toPath());
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] buffer = new byte[4096];
            byte[] all = new byte[0];
            int read;
            while ((read = in.read(buffer)) > 0) {
                if (all.length + read > 1_000_000) {
                    break; // ignore anything over 1 MB
                }
                byte[] bigger = new byte[all.length + read];
                System.arraycopy(all, 0, bigger, 0, all.length);
                System.arraycopy(buffer, 0, bigger, all.length, read);
                all = bigger;
            }
            return new String(all, StandardCharsets.UTF_8);
        }
    }

    private static String readCookie(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) {
            return null;
        }
        String[] parts = header.split(";");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.startsWith(COOKIE + "=")) {
                return part.substring(COOKIE.length() + 1);
            }
        }
        return null;
    }

    /** @return the port the server is listening on */
    public int getPort() {
        return port;
    }
}
