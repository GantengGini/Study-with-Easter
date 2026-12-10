package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import studybuddy.AIServiceException;
import studybuddy.Question;
import studybuddy.QuizAttempt;
import studybuddy.Student;
import studybuddy.StudyBuddyException;
import studybuddy.StudyService;
import studybuddy.Subject;

/**
 * Pop-up window that runs one quiz: one question at a time with Previous /
 * Next buttons, then a results screen where the AI can explain the mistakes.
 */
public class QuizDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final MainFrame frame;
    private final StudyService service;
    private final Student student;
    private final Subject subject;
    private final Question[] questions;
    private final char[] answers;
    private int current = 0;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final JLabel counter = Theme.label("", Theme.BODY_BOLD, Theme.MUTED);
    private final JProgressBar progress = new JProgressBar();
    private final JTextArea questionText = Theme.textArea(3, false);
    private final JRadioButton[] options = new JRadioButton[4];
    private final ButtonGroup group = new ButtonGroup();
    private final Banner banner = Theme.banner();
    private final FlatButton prevButton = new FlatButton("Previous", FlatButton.SECONDARY);
    private final FlatButton nextButton = new FlatButton("Next", FlatButton.PRIMARY);
    private final FlatButton submitButton = new FlatButton("Submit quiz", FlatButton.SUCCESS);

    /**
     * @param frame     main window
     * @param student   student taking the quiz
     * @param subject   subject of the quiz
     * @param questions questions chosen by StudyService.startQuiz
     */
    public QuizDialog(MainFrame frame, Student student, Subject subject, Question[] questions) {
        super(frame, "Quiz - " + subject.getName(), true);
        this.frame = frame;
        this.service = frame.getService();
        this.student = student;
        this.subject = subject;
        this.questions = questions;
        this.answers = new char[questions.length];
        for (int i = 0; i < answers.length; i++) {
            answers[i] = ' '; // not answered yet
        }
        root.add(buildQuestionCard(), "question");
        setContentPane(root);
        setSize(new Dimension(760, 560));
        setLocationRelativeTo(frame);
        showQuestion(0);
    }

    /** Builds the question screen. */
    private JPanel buildQuestionCard() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(Theme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.label(subject.getName(), Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        top.add(counter, BorderLayout.CENTER);
        progress.setMaximum(questions.length);
        top.add(progress, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        JPanel middle = new JPanel();
        middle.setOpaque(false);
        middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
        questionText.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        questionText.setBackground(Theme.CARD);
        questionText.setAlignmentX(LEFT_ALIGNMENT);
        middle.add(questionText);
        middle.add(Box.createVerticalStrut(10));
        for (int i = 0; i < 4; i++) {
            final char letter = Question.LETTERS.charAt(i);
            JRadioButton option = new JRadioButton();
            option.setFont(Theme.BODY);
            option.setBackground(new Color(0xF7F9FC));
            option.setOpaque(true);
            option.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)));
            option.setBorderPainted(true);
            option.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            option.setAlignmentX(LEFT_ALIGNMENT);
            option.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            option.addActionListener(e -> answers[current] = letter);
            options[i] = option;
            group.add(option);
            middle.add(option);
            middle.add(Box.createVerticalStrut(8));
        }
        middle.add(banner);
        panel.add(middle, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        buttons.add(Theme.row(prevButton), BorderLayout.WEST);
        buttons.add(Theme.row(nextButton, submitButton), BorderLayout.EAST);
        panel.add(buttons, BorderLayout.SOUTH);

        prevButton.addActionListener(e -> showQuestion(current - 1));
        nextButton.addActionListener(e -> showQuestion(current + 1));
        submitButton.addActionListener(e -> submit());
        return panel;
    }

    /** Displays question number {@code index}. */
    private void showQuestion(int index) {
        if (index < 0 || index >= questions.length) {
            return;
        }
        current = index;
        Question q = questions[index];
        counter.setText("Question " + (index + 1) + " of " + questions.length + "   ·   " + q.getDifficulty());
        progress.setValue(index + 1);
        questionText.setText(q.getText());
        group.clearSelection();
        for (int i = 0; i < 4; i++) {
            char letter = Question.LETTERS.charAt(i);
            options[i].setText(letter + ")  " + q.getOption(letter));
            options[i].setSelected(answers[index] == letter);
        }
        prevButton.setEnabled(index > 0);
        nextButton.setEnabled(index < questions.length - 1);
        Theme.clearBanner(banner);
    }

    /** Sends the answers to the backend for marking. */
    private void submit() {
        try {
            QuizAttempt attempt = service.submitQuiz(student, subject.getCode(), questions, answers);
            root.add(buildResultCard(attempt), "result");
            cards.show(root, "result");
        } catch (StudyBuddyException e) {
            // e.g. InvalidInputException: "question 3 has not been answered."
            Theme.setBanner(banner, Theme.ERROR, Theme.errorText(e));
        }
    }

    /** Builds the results screen. */
    private JPanel buildResultCard(QuizAttempt attempt) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Theme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        double pct = attempt.getPercentage();
        Color color = pct >= 60 ? Theme.GREEN : (pct >= 40 ? Theme.ORANGE : Theme.RED);
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(Theme.label("Your result", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        top.add(Theme.label(attempt.getScore() + " / " + attempt.getTotal() + "   (" + String.format("%.0f%%", pct) + ")",
                new Font(Font.SANS_SERIF, Font.BOLD, 34), color), BorderLayout.CENTER);
        top.add(Theme.label(StudyService.getFeedback(pct), Theme.BODY, Theme.TEXT), BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        String review = "";
        for (int i = 0; i < questions.length; i++) {
            Question q = questions[i];
            boolean ok = q.isCorrect(answers[i]);
            review += (i + 1) + ". " + (ok ? "[Correct] " : "[Wrong]   ") + q.getText() + "\n"
                    + "   Your answer: " + answers[i] + ") " + q.getOption(answers[i])
                    + (ok ? "" : "\n   Correct answer: " + q.getAnswer() + ") " + q.getOption(q.getAnswer())) + "\n\n";
        }
        JTextArea reviewArea = Theme.textArea(10, false);
        reviewArea.setText(review);
        reviewArea.setCaretPosition(0);
        Banner aiBanner = Theme.banner();
        JPanel middle = new JPanel(new BorderLayout(0, 8));
        middle.setOpaque(false);
        middle.add(aiBanner, BorderLayout.NORTH);
        middle.add(Theme.scroll(reviewArea), BorderLayout.CENTER);
        panel.add(middle, BorderLayout.CENTER);

        FlatButton explain = new FlatButton("Explain my mistakes (AI)", FlatButton.PRIMARY);
        FlatButton close = new FlatButton("Close", FlatButton.SECONDARY);
        explain.setEnabled(attempt.getScore() < attempt.getTotal());
        panel.add(Theme.row(explain, close), BorderLayout.SOUTH);

        close.addActionListener(e -> dispose());
        explain.addActionListener(e -> explainMistakes(explain, aiBanner, reviewArea));
        return panel;
    }

    /** Asks the AI to explain the wrong answers, with an offline fallback. */
    private void explainMistakes(FlatButton button, Banner aiBanner, JTextArea area) {
        button.setEnabled(false);
        button.setText("Please wait...");
        Theme.setBanner(aiBanner, Theme.INFO, "Asking the AI tutor to explain your mistakes...");
        new SwingWorker<String, Void>() {
            private AIServiceException error;

            @Override
            protected String doInBackground() {
                try {
                    return service.explainMistakes(subject, questions, answers);
                } catch (AIServiceException e) {
                    error = e;
                    return null;
                }
            }

            @Override
            protected void done() {
                button.setText("Explain my mistakes (AI)");
                try {
                    if (error != null) {
                        Theme.setBanner(aiBanner, Theme.WARNING, "AI unavailable - " + Theme.errorText(error)
                                + "\nShowing the correct answers instead.");
                        area.setText(service.offlineMistakeSummary(questions, answers));
                    } else {
                        Theme.setBanner(aiBanner, Theme.SUCCESS, "Explanation from the AI tutor (saved in ai_log.txt)");
                        area.setText(get());
                    }
                    area.setCaretPosition(0);
                } catch (Exception e) {
                    area.setText("Something went wrong: " + e.getMessage());
                }
            }
        }.execute();
    }
}
