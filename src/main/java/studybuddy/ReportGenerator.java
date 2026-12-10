package studybuddy;

/**
 * Builds text reports (student progress, class results, system summary,
 * leaderboard) and saves them as .txt files in the reports folder.
 */
public class ReportGenerator {

    /**
     * Reads the last lines of the AI log.
     *
     * @param maxLines how many lines to return
     * @return the log text, or a message if it is empty
     */
    public static String readRecentAILog(int maxLines) {
        String[] lines = FileManager.readLines(AIHelper.LOG_FILE);
        if (lines.length == 0) {
            return "The AI log is empty. AI replies will appear here after the AI is used.";
        }
        int start = Math.max(0, lines.length - maxLines);
        String text = "----- Last " + (lines.length - start) + " lines of " + AIHelper.LOG_FILE + " -----\n";
        for (int i = start; i < lines.length; i++) {
            text += lines[i] + "\n";
        }
        return text;
    }

    /**
     * Builds a text progress bar recursively, e.g. progressBar(3, 5) = "###--".
     *
     * @param filled number of '#' characters
     * @param width  total width of the bar
     * @return the bar
     */
    public static String progressBar(int filled, int width) {
        if (width <= 0) {
            return "";
        }
        return (filled > 0 ? "#" : "-") + progressBar(filled - 1, width - 1);
    }

    /**
     * Saves a report to reports/&lt;prefix&gt;_&lt;timestamp&gt;.txt.
     *
     * @param prefix  start of the file name
     * @param content report text
     * @return path of the saved file, or null if saving failed
     */
    public static String saveReport(String prefix, String content) {
        FileManager.ensureDirectory(FileManager.REPORT_DIR);
        String path = FileManager.REPORT_DIR + "/" + prefix + "_" + FileManager.fileStamp() + ".txt";
        if (FileManager.writeLines(path, content)) {
            return path;
        }
        return null;
    }

    /** Header used at the top of every report. */
    private static String header(String title) {
        return "==============================================================\n"
                + " StudywithEaster - " + title + "\n"
                + " Generated: " + FileManager.now() + "\n"
                + "==============================================================\n";
    }

    /**
     * Builds a progress report for one student: average per subject and full history.
     *
     * @param store   data store
     * @param student the student
     * @return report text
     */
    public static String buildStudentReport(DataStore store, Student student) {
        String r = header("Student Progress Report");
        r += "Student  : " + student.getFullName() + " (" + student.getUsername() + ")\n";
        r += "Programme: " + student.getProgramme() + "\n\n";

        r += "Average score by subject:\n";
        for (int i = 0; i < store.getSubjectCount(); i++) {
            Subject s = store.getSubject(i);
            double avg = store.getAveragePercent(student.getUsername(), s.getCode());
            int count = store.countAttempts(student.getUsername(), s.getCode());
            if (avg < 0) {
                r += String.format("  %-9s %-30s not attempted\n", s.getCode(), s.getName());
            } else {
                r += String.format("  %-9s %-30s %5.1f%% [%s] (%d quiz%s)\n", s.getCode(), s.getName(), avg,
                        progressBar((int) Math.round(avg / 10), 10), count, count == 1 ? "" : "zes");
            }
        }

        double overall = store.getAveragePercent(student.getUsername(), null);
        r += "\nOverall average: " + (overall < 0 ? "no quizzes yet" : String.format("%.1f%%", overall)) + "\n";
        if (overall >= 0) {
            r += "Feedback: " + StudyService.getFeedback(overall) + "\n";
        }

        QuizAttempt[] list = store.getAttemptsByUser(student.getUsername());
        r += "\nQuiz history (" + list.length + " attempts):\n";
        for (int i = 0; i < list.length; i++) {
            QuizAttempt a = list[i];
            r += String.format("  %s  %-16s %-9s %2d/%-2d (%5.1f%%)\n", a.getId(), a.getDateTime(),
                    a.getSubjectCode(), a.getScore(), a.getTotal(), a.getPercentage());
        }
        return r;
    }

    /**
     * Builds a results report for every subject taught by a tutor.
     *
     * @param store data store
     * @param tutor the tutor
     * @return report text
     */
    public static String buildClassReport(DataStore store, Tutor tutor) {
        String r = header("Class Results Report");
        r += "Tutor: " + tutor.getFullName() + " (" + tutor.getUsername() + ")\n";
        Subject[] mine = store.getSubjectsByTutor(tutor.getUsername());
        if (mine.length == 0) {
            return r + "\nYou do not own any subjects yet.\n";
        }
        for (int s = 0; s < mine.length; s++) {
            Subject subject = mine[s];
            r += "\n" + subject.getCode() + " - " + subject.getName()
                    + " (" + store.countQuestions(subject.getCode()) + " questions)\n";
            int count = 0;
            double total = 0;
            double best = -1;
            double worst = 101;
            for (int i = 0; i < store.getAttemptCount(); i++) {
                QuizAttempt a = store.getAttempt(i);
                if (a.getSubjectCode().equalsIgnoreCase(subject.getCode())) {
                    User u = store.findUser(a.getUsername());
                    String name = (u == null) ? a.getUsername() + " (deleted)" : u.getFullName();
                    r += String.format("  %-16s %-22s %2d/%-2d (%5.1f%%)\n", a.getDateTime(), name,
                            a.getScore(), a.getTotal(), a.getPercentage());
                    count++;
                    total += a.getPercentage();
                    best = Math.max(best, a.getPercentage());
                    worst = Math.min(worst, a.getPercentage());
                }
            }
            if (count == 0) {
                r += "  No attempts yet.\n";
            } else {
                r += String.format("  Attempts: %d | Average: %.1f%% | Highest: %.1f%% | Lowest: %.1f%%\n",
                        count, total / count, best, worst);
            }
        }
        return r;
    }

    /**
     * Builds a summary of the whole system for the admin.
     *
     * @param store data store
     * @return report text
     */
    public static String buildSystemReport(DataStore store) {
        String r = header("System Summary Report");
        r += "Users      : " + store.getUserCount() + " (students " + store.countUsersByRole("STUDENT")
                + ", tutors " + store.countUsersByRole("TUTOR") + ", admins " + store.countUsersByRole("ADMIN") + ")\n";
        r += "Subjects   : " + store.getSubjectCount() + "\n";
        r += "Questions  : " + store.getQuestionCount() + "\n";
        r += "Quizzes    : " + store.getAttemptCount() + "\n";
        r += "Study plans: " + store.getPlanCount() + "\n\n";

        int aiQuestions = 0;
        for (int i = 0; i < store.getQuestionCount(); i++) {
            if (store.getQuestion(i).getSource().equals("AI")) {
                aiQuestions++;
            }
        }
        r += "AI-generated questions in bank: " + aiQuestions + "\n\n";

        r += "Questions and quizzes per subject:\n";
        for (int i = 0; i < store.getSubjectCount(); i++) {
            Subject s = store.getSubject(i);
            int quizzes = 0;
            for (int j = 0; j < store.getAttemptCount(); j++) {
                if (store.getAttempt(j).getSubjectCode().equalsIgnoreCase(s.getCode())) {
                    quizzes++;
                }
            }
            r += String.format("  %-9s %-30s questions: %3d  quizzes: %3d\n", s.getCode(), s.getName(),
                    store.countQuestions(s.getCode()), quizzes);
        }
        r += "\n" + buildLeaderboard(store);
        return r;
    }

    /**
     * Ranks students by their overall average score (bubble sort on parallel arrays).
     *
     * @param store data store
     * @return leaderboard text (top 10)
     */
    public static String buildLeaderboard(DataStore store) {
        int n = store.getUserCount();
        String[] names = new String[n];
        double[] averages = new double[n];
        int[] quizzes = new int[n];
        int count = 0;

        for (int i = 0; i < n; i++) {
            User u = store.getUser(i);
            if (u instanceof Student) {
                double avg = store.getAveragePercent(u.getUsername(), null);
                if (avg >= 0) {
                    names[count] = u.getFullName();
                    averages[count] = avg;
                    quizzes[count] = store.countAttempts(u.getUsername(), null);
                    count++;
                }
            }
        }

        // Bubble sort, highest average first.
        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - 1 - i; j++) {
                if (averages[j] < averages[j + 1]) {
                    double tempAvg = averages[j];
                    averages[j] = averages[j + 1];
                    averages[j + 1] = tempAvg;
                    String tempName = names[j];
                    names[j] = names[j + 1];
                    names[j + 1] = tempName;
                    int tempQuiz = quizzes[j];
                    quizzes[j] = quizzes[j + 1];
                    quizzes[j + 1] = tempQuiz;
                }
            }
        }

        String r = "===== LEADERBOARD (overall average) =====\n";
        if (count == 0) {
            return r + "No quizzes have been taken yet.\n";
        }
        for (int i = 0; i < count && i < 10; i++) {
            r += String.format("%2d. %-22s %5.1f%%  (%d quiz%s)\n", i + 1, names[i], averages[i],
                    quizzes[i], quizzes[i] == 1 ? "" : "zes");
        }
        return r;
    }
}
