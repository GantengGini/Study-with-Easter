package studybuddy;

/**
 * Runs a multiple-choice quiz in the text (console) version: asks the
 * questions chosen by StudyService, submits the answers for marking and
 * optionally asks the AI to explain the wrong answers.
 */
public class QuizEngine {

    /**
     * Runs a quiz for a student in the console.
     *
     * @param ctx          shared console objects
     * @param student      student taking the quiz
     * @param subject      subject of the quiz
     * @param numQuestions how many questions to ask
     */
    public static void runQuiz(AppContext ctx, Student student, Subject subject, int numQuestions) {
        StudyService service = ctx.getService();
        Question[] questions;
        try {
            questions = service.startQuiz(subject.getCode(), numQuestions);
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
            return;
        }

        char[] answers = new char[questions.length];
        System.out.println();
        System.out.println("--- Quiz: " + subject.getName() + " (" + questions.length + " questions) ---");
        for (int i = 0; i < questions.length; i++) {
            Question q = questions[i];
            q.display(i + 1);
            answers[i] = ctx.getInput().readLetter("Your answer (A-D): ", Question.LETTERS);
            if (q.isCorrect(answers[i])) {
                System.out.println("Correct!");
            } else {
                System.out.println("Wrong. The correct answer is " + q.getAnswer() + ") " + q.getOption(q.getAnswer()));
            }
        }

        QuizAttempt attempt;
        try {
            attempt = service.submitQuiz(student, subject.getCode(), questions, answers);
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
            return;
        }

        double percent = attempt.getPercentage();
        System.out.println();
        System.out.println("===== RESULT =====");
        System.out.printf("Score: %d / %d (%.1f%%)%n", attempt.getScore(), attempt.getTotal(), percent);
        System.out.println("[" + ReportGenerator.progressBar((int) Math.round(percent / 5), 20) + "]");
        System.out.println(StudyService.getFeedback(percent));

        if (attempt.getScore() < attempt.getTotal()
                && ctx.getInput().confirm("Ask the AI tutor to explain your wrong answers? (Y/N): ")) {
            System.out.println("Asking the AI tutor, please wait...");
            try {
                AppContext.printAIBox("AI Tutor: explanation of your mistakes",
                        service.explainMistakes(subject, questions, answers));
            } catch (AIServiceException e) {
                AppContext.printAIFallback(e);
                System.out.println(service.offlineMistakeSummary(questions, answers));
            }
        }
    }
}
