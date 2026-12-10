package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import studybuddy.AIServiceException;
import studybuddy.DataStore;
import studybuddy.QuizAttempt;
import studybuddy.ReportGenerator;
import studybuddy.Student;
import studybuddy.StudyBuddyException;
import studybuddy.StudyPlan;
import studybuddy.Subject;

/**
 * Student screens: dashboard, quizzes, history, AI tutor, study planner,
 * reports and account.
 */
public class StudentDashboard extends DashboardPanel {

    private static final long serialVersionUID = 1L;

    private final Student student;
    private final DataStore store;

    // Dashboard page
    private final JPanel statsRow = new JPanel(new GridLayout(1, 4, 14, 0));
    private final JPanel progressList = new JPanel();
    private final JTextArea leaderboardArea = Theme.reportArea();

    // Quiz page
    private final ArrayTableModel quizSubjectModel = new ArrayTableModel("Code", "Subject", "Tutor", "Questions");
    private final JTable quizSubjectTable = Theme.table(quizSubjectModel);
    private Subject[] quizSubjects = new Subject[0];

    // History page
    private final ArrayTableModel historyModel = new ArrayTableModel("ID", "Date", "Subject", "Score", "Percent");
    private final JLabel historySummary = Theme.label(" ", Theme.BODY_BOLD, Theme.NAVY);

    // AI tutor page
    private final JComboBox<String> tutorSubjectBox = new JComboBox<>();
    private Subject[] tutorSubjects = new Subject[0];

    // Study plan page
    private final ArrayTableModel planModel = new ArrayTableModel("Saved on", "Source", "Days");
    private final JTable planTable = Theme.table(planModel);
    private StudyPlan[] savedPlans = new StudyPlan[0];

    /**
     * @param frame   main window
     * @param student logged-in student
     */
    public StudentDashboard(MainFrame frame, Student student) {
        super(frame, student);
        this.student = student;
        this.store = frame.getService().getStore();
        start();
    }

    @Override
    protected void buildPages() {
        addPage("Dashboard", buildHomePage(), this::refreshHome);
        addPage("Take a Quiz", buildQuizPage(), this::refreshQuizSubjects);
        addPage("Quiz History", buildHistoryPage(), this::refreshHistory);
        addPage("AI Tutor", buildTutorPage(), this::refreshTutorSubjects);
        addPage("Study Planner", buildPlanPage(), this::refreshPlans);
        addPage("Reports", buildReportsPage(), null);
        addPage("Account", buildAccountPage(), null);
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    private JComponent buildHomePage() {
        JPanel page = newPage("Hello, " + student.getFullName() + "!", "Here is how your learning is going");
        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        statsRow.setOpaque(false);
        center.add(statsRow, BorderLayout.NORTH);

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        JPanel progressCard = Theme.card(new BorderLayout(0, 10));
        progressCard.add(Theme.label("Average score by subject", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        progressList.setOpaque(false);
        progressList.setLayout(new BoxLayout(progressList, BoxLayout.Y_AXIS));
        progressCard.add(progressList, BorderLayout.CENTER);
        lower.add(progressCard);

        JPanel boardCard = Theme.card(new BorderLayout(0, 10));
        boardCard.add(Theme.label("Leaderboard", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        boardCard.add(Theme.scroll(leaderboardArea), BorderLayout.CENTER);
        lower.add(boardCard);
        center.add(lower, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    /** One statistic tile. */
    private JPanel statCard(String title, String value, Color accent) {
        JPanel card = Theme.card(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent), Theme.cardBorder()));
        card.add(Theme.label(title, Theme.SMALL, Theme.MUTED), BorderLayout.NORTH);
        card.add(Theme.label(value, new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 26), Theme.TEXT),
                BorderLayout.CENTER);
        return card;
    }

    private void refreshHome() {
        String username = student.getUsername();
        double overall = store.getAveragePercent(username, null);
        statsRow.removeAll();
        statsRow.add(statCard("Quizzes taken", String.valueOf(store.countAttempts(username, null)), Theme.BLUE));
        statsRow.add(statCard("Overall average", overall < 0 ? "-" : String.format("%.0f%%", overall), Theme.GREEN));
        statsRow.add(statCard("Subjects available", String.valueOf(store.getSubjectCount()), Theme.ORANGE));
        statsRow.add(statCard("Saved study plans", String.valueOf(store.getPlansByUser(username).length), Theme.NAVY));

        progressList.removeAll();
        for (int i = 0; i < store.getSubjectCount(); i++) {
            Subject s = store.getSubject(i);
            double avg = store.getAveragePercent(username, s.getCode());
            int count = store.countAttempts(username, s.getCode());
            JPanel row = new JPanel(new BorderLayout(10, 4));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            row.add(Theme.label(s.getName(), Theme.BODY_BOLD, Theme.TEXT), BorderLayout.NORTH);
            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue(avg < 0 ? 0 : (int) Math.round(avg));
            bar.setStringPainted(true);
            bar.setString(avg < 0 ? "not attempted" : String.format("%.0f%%  (%d quiz%s)", avg, count, count == 1 ? "" : "zes"));
            bar.setPreferredSize(new Dimension(200, 22));
            row.add(bar, BorderLayout.CENTER);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            progressList.add(row);
        }
        progressList.add(Box.createVerticalGlue());
        leaderboardArea.setText(ReportGenerator.buildLeaderboard(store));
        statsRow.revalidate();
        progressList.revalidate();
        repaint();
    }

    // ------------------------------------------------------------------
    // Take a quiz
    // ------------------------------------------------------------------

    private JComponent buildQuizPage() {
        JPanel page = newPage("Take a quiz", "Choose a subject, pick how many questions, then start");
        JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 10, 1));
        FlatButton startButton = new FlatButton("Start quiz", FlatButton.PRIMARY);

        JPanel card = Theme.card(new BorderLayout(0, 12));
        card.add(Theme.scroll(quizSubjectTable), BorderLayout.CENTER);
        card.add(Theme.row(Theme.label("Number of questions:", Theme.BODY_BOLD, Theme.TEXT), countSpinner, startButton),
                BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);

        startButton.addActionListener(e -> {
            int row = quizSubjectTable.getSelectedRow();
            if (row < 0) {
                Theme.showInfo(this, "Please select a subject in the table first.");
                return;
            }
            Subject subject = quizSubjects[row];
            int count = (Integer) countSpinner.getValue();
            try {
                // The backend checks the subject has enough questions (throws InvalidInputException if not).
                QuizDialog dialog = new QuizDialog(frame, student, subject, service.startQuiz(subject.getCode(), count));
                dialog.setVisible(true);
                refreshQuizSubjects();
            } catch (StudyBuddyException ex) {
                showError(ex);
            }
        });
        return page;
    }

    private void refreshQuizSubjects() {
        quizSubjects = store.getAllSubjects();
        Object[][] rows = new Object[quizSubjects.length][];
        for (int i = 0; i < quizSubjects.length; i++) {
            Subject s = quizSubjects[i];
            rows[i] = new Object[]{s.getCode(), s.getName(), s.getTutorUsername(), store.countQuestions(s.getCode())};
        }
        quizSubjectModel.setRows(rows);
        if (rows.length > 0) {
            quizSubjectTable.setRowSelectionInterval(0, 0);
        }
    }

    // ------------------------------------------------------------------
    // History
    // ------------------------------------------------------------------

    private JComponent buildHistoryPage() {
        JPanel page = newPage("Quiz history", "Every quiz you have taken is saved in attempts.txt");
        JPanel card = Theme.card(new BorderLayout(0, 12));
        card.add(Theme.scroll(Theme.table(historyModel)), BorderLayout.CENTER);
        card.add(historySummary, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private void refreshHistory() {
        QuizAttempt[] list = store.getAttemptsByUser(student.getUsername());
        Object[][] rows = new Object[list.length][];
        for (int i = 0; i < list.length; i++) {
            QuizAttempt a = list[i];
            rows[i] = new Object[]{a.getId(), a.getDateTime(), a.getSubjectCode(),
                a.getScore() + " / " + a.getTotal(), String.format("%.1f%%", a.getPercentage())};
        }
        historyModel.setRows(rows);
        double avg = store.getAveragePercent(student.getUsername(), null);
        historySummary.setText(list.length == 0 ? "You have not taken any quizzes yet."
                : String.format("%d quizzes  ·  overall average %.1f%%  ·  %s", list.length, avg,
                        studybuddy.StudyService.getFeedback(avg)));
    }

    // ------------------------------------------------------------------
    // AI tutor
    // ------------------------------------------------------------------

    private JComponent buildTutorPage() {
        JPanel page = newPage("AI Tutor", "Ask anything about your subjects - the AI explains it with an example");
        JTextArea questionArea = Theme.textArea(3, true);
        JTextArea answerArea = Theme.textArea(14, false);
        Banner banner = Theme.banner();
        FlatButton askButton = new FlatButton("Ask the AI tutor", FlatButton.PRIMARY);

        JPanel top = Theme.card(new BorderLayout(0, 10));
        top.add(Theme.row(Theme.label("Subject:", Theme.BODY_BOLD, Theme.TEXT), tutorSubjectBox), BorderLayout.NORTH);
        top.add(Theme.scroll(questionArea), BorderLayout.CENTER);
        top.add(Theme.row(askButton), BorderLayout.SOUTH);

        JPanel bottom = Theme.card(new BorderLayout(0, 10));
        bottom.add(banner, BorderLayout.NORTH);
        bottom.add(Theme.scroll(answerArea), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(bottom, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);

        questionArea.setText("How does a do-while loop differ from a while loop?");
        askButton.addActionListener(e -> {
            int index = tutorSubjectBox.getSelectedIndex();
            Subject subject = index <= 0 ? null : tutorSubjects[index - 1];
            String question = questionArea.getText();
            answerArea.setText("");
            Theme.setBanner(banner, Theme.INFO, "Asking the AI tutor...");
            runInBackground(askButton, () -> service.askTutor(subject, question),
                    reply -> {
                        Theme.setBanner(banner, Theme.SUCCESS, "Answer from the AI tutor (saved in ai_log.txt)");
                        answerArea.setText(reply);
                        answerArea.setCaretPosition(0);
                    },
                    error -> {
                        if (error instanceof AIServiceException) {
                            Theme.setBanner(banner, Theme.WARNING, "AI unavailable - " + Theme.errorText(error)
                                    + "\nShowing offline help from the question bank instead.");
                            answerArea.setText(service.offlineTutorHelp(subject, question));
                        } else {
                            Theme.setBanner(banner, Theme.ERROR, Theme.errorText(error));
                        }
                    });
        });
        return page;
    }

    private void refreshTutorSubjects() {
        tutorSubjects = store.getAllSubjects();
        tutorSubjectBox.removeAllItems();
        tutorSubjectBox.addItem("General question (no subject)");
        for (int i = 0; i < tutorSubjects.length; i++) {
            tutorSubjectBox.addItem(tutorSubjects[i].toString());
        }
        if (tutorSubjects.length > 0) {
            tutorSubjectBox.setSelectedIndex(1);
        }
    }

    // ------------------------------------------------------------------
    // Study planner
    // ------------------------------------------------------------------

    private JComponent buildPlanPage() {
        JPanel page = newPage("Study planner", "A day-by-day plan built from your own quiz results");
        JSpinner daysSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 30, 1));
        JSpinner hoursSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 12, 1));
        JTextField goalField = Theme.textField(22);
        goalField.setText("Score an A in my final exam");
        JTextArea planArea = Theme.textArea(14, false);
        Banner banner = Theme.banner();
        FlatButton generate = new FlatButton("Generate plan", FlatButton.PRIMARY);
        FlatButton save = new FlatButton("Save plan", FlatButton.SUCCESS);
        save.setEnabled(false);
        final String[] lastPlan = new String[3]; // text, source, days

        JPanel form = Theme.card(new BorderLayout(0, 10));
        form.add(Theme.row(Theme.label("Days until exam:", Theme.BODY_BOLD, Theme.TEXT), daysSpinner,
                Theme.label("  Hours per day:", Theme.BODY_BOLD, Theme.TEXT), hoursSpinner,
                Theme.label("  Goal:", Theme.BODY_BOLD, Theme.TEXT), goalField), BorderLayout.NORTH);
        form.add(Theme.row(generate, save), BorderLayout.SOUTH);

        JPanel result = Theme.card(new BorderLayout(0, 10));
        result.add(banner, BorderLayout.NORTH);
        result.add(Theme.scroll(planArea), BorderLayout.CENTER);

        JPanel saved = Theme.card(new BorderLayout(0, 10));
        saved.setPreferredSize(new Dimension(300, 10));
        saved.add(Theme.label("Saved plans", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        saved.add(Theme.scroll(planTable), BorderLayout.CENTER);
        saved.add(Theme.label("Click a plan to open it", Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);

        JPanel lower = new JPanel(new BorderLayout(14, 0));
        lower.setOpaque(false);
        lower.add(result, BorderLayout.CENTER);
        lower.add(saved, BorderLayout.EAST);
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(form, BorderLayout.NORTH);
        center.add(lower, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);

        generate.addActionListener(e -> {
            int days = (Integer) daysSpinner.getValue();
            int hours = (Integer) hoursSpinner.getValue();
            String goal = goalField.getText();
            save.setEnabled(false);
            Theme.setBanner(banner, Theme.INFO, "Creating your study plan...");
            runInBackground(generate, () -> service.studyPlanAI(student, days, hours, goal),
                    plan -> {
                        showPlan(planArea, banner, save, lastPlan, plan, "AI", days);
                        Theme.setBanner(banner, Theme.SUCCESS, "Plan created by the AI from your quiz results.");
                    },
                    error -> {
                        if (error instanceof AIServiceException) {
                            try {
                                showPlan(planArea, banner, save, lastPlan,
                                        service.studyPlanOffline(student, days, hours), "OFFLINE", days);
                                Theme.setBanner(banner, Theme.WARNING, "AI unavailable - " + Theme.errorText(error)
                                        + "\nShowing an offline plan (weakest subjects first) instead.");
                            } catch (StudyBuddyException ex) {
                                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
                            }
                        } else {
                            Theme.setBanner(banner, Theme.ERROR, Theme.errorText(error));
                        }
                    });
        });

        save.addActionListener(e -> {
            try {
                service.savePlan(student, Integer.parseInt(lastPlan[2]), lastPlan[1], lastPlan[0]);
                Theme.setBanner(banner, Theme.SUCCESS, "Study plan saved to studyplans.txt.");
                save.setEnabled(false);
                refreshPlans();
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });

        planTable.getSelectionModel().addListSelectionListener(e -> {
            int row = planTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && row >= 0 && row < savedPlans.length) {
                planArea.setText(savedPlans[row].getPlanText());
                planArea.setCaretPosition(0);
                Theme.setBanner(banner, Theme.INFO, "Saved plan from " + savedPlans[row].getCreatedAt()
                        + " (" + savedPlans[row].getSource() + ")");
                save.setEnabled(false);
            }
        });
        return page;
    }

    /** Displays a newly generated plan and remembers it for saving. */
    private void showPlan(JTextArea area, Banner banner, FlatButton save, String[] lastPlan, String text,
            String source, int days) {
        lastPlan[0] = text;
        lastPlan[1] = source;
        lastPlan[2] = String.valueOf(days);
        area.setText(text);
        area.setCaretPosition(0);
        save.setEnabled(true);
    }

    private void refreshPlans() {
        savedPlans = store.getPlansByUser(student.getUsername());
        Object[][] rows = new Object[savedPlans.length][];
        for (int i = 0; i < savedPlans.length; i++) {
            rows[i] = new Object[]{savedPlans[i].getCreatedAt(), savedPlans[i].getSource(), savedPlans[i].getDays()};
        }
        planModel.setRows(rows);
    }

    // ------------------------------------------------------------------
    // Reports
    // ------------------------------------------------------------------

    private JComponent buildReportsPage() {
        JPanel page = newPage("Reports", "Generate your progress report - it is saved as a .txt file in the reports folder");
        JTextArea area = Theme.reportArea();
        Banner banner = Theme.banner();
        FlatButton progress = new FlatButton("Generate progress report", FlatButton.PRIMARY);
        FlatButton board = new FlatButton("Show leaderboard", FlatButton.SECONDARY);

        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(Theme.row(progress, board), BorderLayout.NORTH);
        top.add(banner, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        card.add(Theme.scroll(area), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);

        progress.addActionListener(e -> {
            String report = ReportGenerator.buildStudentReport(store, student);
            String path = ReportGenerator.saveReport("progress_" + student.getUsername(), report);
            area.setText(report);
            area.setCaretPosition(0);
            Theme.setBanner(banner, path == null ? Theme.ERROR : Theme.SUCCESS,
                    path == null ? "The report could not be saved." : "Report saved to " + path);
        });
        board.addActionListener(e -> {
            area.setText(ReportGenerator.buildLeaderboard(store));
            Theme.clearBanner(banner);
        });
        return page;
    }
}
