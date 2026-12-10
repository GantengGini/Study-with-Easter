package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import studybuddy.AIServiceException;
import studybuddy.DataStore;
import studybuddy.Question;
import studybuddy.ReportGenerator;
import studybuddy.StudyBuddyException;
import studybuddy.StudyService;
import studybuddy.Subject;
import studybuddy.Tutor;

/**
 * Tutor screens: subjects, question bank, add question, AI question
 * generator, class report and account.
 */
public class TutorDashboard extends DashboardPanel {

    private static final long serialVersionUID = 1L;

    private final Tutor tutor;
    private final DataStore store;

    // My subjects
    private final ArrayTableModel subjectModel = new ArrayTableModel("Code", "Name", "Description", "Questions");

    // Question bank
    private final ArrayTableModel bankModel = new ArrayTableModel("ID", "Subject", "Question", "Answer", "Difficulty", "Source");
    private final JTable bankTable = Theme.table(bankModel);
    private final JComboBox<String> bankFilter = new JComboBox<>();
    private final JTextField searchField = Theme.textField(16);
    private Question[] bankQuestions = new Question[0];
    private Subject[] allSubjects = new Subject[0];

    // Subject pickers for the add-question and AI pages (own subjects only)
    private final JComboBox<String> addSubjectBox = new JComboBox<>();
    private final JComboBox<String> aiSubjectBox = new JComboBox<>();
    private Subject[] mySubjects = new Subject[0];

    // AI drafts
    private final ArrayTableModel draftModel = new ArrayTableModel("Add?", "Question", "A", "B", "C", "D", "Answer");
    private Question[] drafts = new Question[0];

    /**
     * @param frame main window
     * @param tutor logged-in tutor
     */
    public TutorDashboard(MainFrame frame, Tutor tutor) {
        super(frame, tutor);
        this.tutor = tutor;
        this.store = frame.getService().getStore();
        start();
    }

    @Override
    protected void buildPages() {
        addPage("My Subjects", buildSubjectsPage(), this::refreshSubjects);
        addPage("Question Bank", buildBankPage(), this::refreshBank);
        addPage("Add Question", buildAddQuestionPage(), this::refreshMySubjectBoxes);
        addPage("AI Question Generator", buildGeneratorPage(), this::refreshMySubjectBoxes);
        addPage("Class Report", buildReportPage(), null);
        addPage("Account", buildAccountPage(), null);
    }

    /** Reloads the list of subjects this tutor owns. */
    private void loadMySubjects() {
        mySubjects = store.getSubjectsByTutor(tutor.getUsername());
    }

    // ------------------------------------------------------------------
    // My subjects
    // ------------------------------------------------------------------

    private JComponent buildSubjectsPage() {
        JPanel page = newPage("My subjects", "Subjects you own - only you can manage their questions");
        JTextField code = Theme.textField(10);
        JTextField name = Theme.textField(20);
        JTextField description = Theme.textField(30);
        Banner banner = Theme.banner();
        FlatButton add = new FlatButton("Add subject", FlatButton.PRIMARY);

        JPanel tableCard = Theme.card(new BorderLayout());
        tableCard.add(Theme.scroll(Theme.table(subjectModel)), BorderLayout.CENTER);

        JPanel formCard = Theme.card(new BorderLayout(0, 10));
        formCard.add(Theme.label("Add a new subject", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        formCard.add(Theme.form(new String[]{"Code (e.g. PHY101)", "Name", "Description"},
                new JComponent[]{code, name, description}), BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(Theme.row(add), BorderLayout.NORTH);
        south.add(banner, BorderLayout.SOUTH);
        formCard.add(south, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(tableCard, BorderLayout.CENTER);
        center.add(formCard, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);

        add.addActionListener(e -> {
            try {
                Subject s = service.addSubject(tutor, code.getText(), name.getText(), description.getText());
                Theme.setBanner(banner, Theme.SUCCESS, "Subject " + s.getCode() + " added.");
                code.setText("");
                name.setText("");
                description.setText("");
                refreshSubjects();
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });
        return page;
    }

    private void refreshSubjects() {
        loadMySubjects();
        Object[][] rows = new Object[mySubjects.length][];
        for (int i = 0; i < mySubjects.length; i++) {
            Subject s = mySubjects[i];
            rows[i] = new Object[]{s.getCode(), s.getName(), s.getDescription(), store.countQuestions(s.getCode())};
        }
        subjectModel.setRows(rows);
    }

    // ------------------------------------------------------------------
    // Question bank
    // ------------------------------------------------------------------

    private JComponent buildBankPage() {
        JPanel page = newPage("Question bank", "Browse, search and delete questions");
        FlatButton search = new FlatButton("Search", FlatButton.SECONDARY);
        FlatButton delete = new FlatButton("Delete selected", FlatButton.DANGER);
        Banner banner = Theme.banner();

        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.row(Theme.label("Subject:", Theme.BODY_BOLD, Theme.TEXT), bankFilter,
                Theme.label("   Keyword:", Theme.BODY_BOLD, Theme.TEXT), searchField, search), BorderLayout.NORTH);
        top.add(banner, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        bankTable.getColumnModel().getColumn(2).setPreferredWidth(420);
        card.add(Theme.scroll(bankTable), BorderLayout.CENTER);
        card.add(Theme.row(delete), BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);

        bankFilter.addActionListener(e -> {
            searchField.setText("");
            showBankQuestions();
        });
        search.addActionListener(e -> showBankQuestions());
        searchField.addActionListener(e -> showBankQuestions());
        delete.addActionListener(e -> {
            int row = bankTable.getSelectedRow();
            if (row < 0) {
                Theme.setBanner(banner, Theme.INFO, "Select a question in the table first.");
                return;
            }
            Question q = bankQuestions[row];
            try {
                service.checkCanDeleteQuestion(tutor, q.getId());
                if (!Theme.confirm(this, "Delete question " + q.getId() + "?\n" + q.getText())) {
                    return;
                }
                service.deleteQuestion(tutor, q.getId());
                Theme.setBanner(banner, Theme.SUCCESS, "Question " + q.getId() + " deleted.");
                showBankQuestions();
            } catch (StudyBuddyException ex) {
                // PermissionDeniedException when the question belongs to another tutor's subject.
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });
        return page;
    }

    private void refreshBank() {
        allSubjects = store.getAllSubjects();
        bankFilter.removeAllItems();
        bankFilter.addItem("All subjects");
        for (int i = 0; i < allSubjects.length; i++) {
            bankFilter.addItem(allSubjects[i].toString());
        }
        showBankQuestions();
    }

    /** Fills the table using the subject filter and keyword. */
    private void showBankQuestions() {
        int index = bankFilter.getSelectedIndex();
        String keyword = searchField.getText().trim().toLowerCase();
        String code = index <= 0 || index - 1 >= allSubjects.length ? null : allSubjects[index - 1].getCode();

        int count = 0;
        Question[] temp = new Question[store.getQuestionCount()];
        for (int i = 0; i < store.getQuestionCount(); i++) {
            Question q = store.getQuestion(i);
            boolean subjectOk = code == null || q.getSubjectCode().equalsIgnoreCase(code);
            boolean keywordOk = keyword.isEmpty() || q.getText().toLowerCase().contains(keyword);
            if (subjectOk && keywordOk) {
                temp[count++] = q;
            }
        }
        bankQuestions = new Question[count];
        Object[][] rows = new Object[count][];
        for (int i = 0; i < count; i++) {
            Question q = temp[i];
            bankQuestions[i] = q;
            rows[i] = new Object[]{q.getId(), q.getSubjectCode(), q.getText(),
                q.getAnswer() + ") " + q.getOption(q.getAnswer()), q.getDifficulty(), q.getSource()};
        }
        bankModel.setRows(rows);
    }

    // ------------------------------------------------------------------
    // Add question
    // ------------------------------------------------------------------

    private JComponent buildAddQuestionPage() {
        JPanel page = newPage("Add a question", "Write a multiple-choice question for one of your subjects");
        JTextArea text = Theme.textArea(3, true);
        JTextField a = Theme.textField(30);
        JTextField b = Theme.textField(30);
        JTextField c = Theme.textField(30);
        JTextField d = Theme.textField(30);
        JComboBox<String> answer = new JComboBox<>(new String[]{"A", "B", "C", "D"});
        JComboBox<String> difficulty = new JComboBox<>(StudyService.DIFFICULTIES);
        Banner banner = Theme.banner();
        FlatButton add = new FlatButton("Add question", FlatButton.PRIMARY);

        JPanel card = Theme.card(new BorderLayout(0, 12));
        card.add(Theme.form(new String[]{"Subject", "Question", "Option A", "Option B", "Option C", "Option D",
            "Correct answer", "Difficulty"},
                new JComponent[]{addSubjectBox, Theme.scroll(text), a, b, c, d, answer, difficulty}), BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(Theme.row(add), BorderLayout.NORTH);
        south.add(banner, BorderLayout.SOUTH);
        card.add(south, BorderLayout.SOUTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        page.add(holder, BorderLayout.CENTER);

        add.addActionListener(e -> {
            int index = addSubjectBox.getSelectedIndex();
            if (index < 0 || index >= mySubjects.length) {
                Theme.setBanner(banner, Theme.ERROR, "You do not own any subjects yet. Add one in My Subjects first.");
                return;
            }
            try {
                Question q = service.addQuestion(tutor, mySubjects[index].getCode(), text.getText(), a.getText(),
                        b.getText(), c.getText(), d.getText(), ((String) answer.getSelectedItem()).charAt(0),
                        (String) difficulty.getSelectedItem(), "MANUAL");
                Theme.setBanner(banner, Theme.SUCCESS, "Question " + q.getId() + " added to " + q.getSubjectCode() + ".");
                text.setText("");
                a.setText("");
                b.setText("");
                c.setText("");
                d.setText("");
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });
        return page;
    }

    private void refreshMySubjectBoxes() {
        loadMySubjects();
        addSubjectBox.removeAllItems();
        aiSubjectBox.removeAllItems();
        for (int i = 0; i < mySubjects.length; i++) {
            addSubjectBox.addItem(mySubjects[i].toString());
            aiSubjectBox.addItem(mySubjects[i].toString());
        }
    }

    // ------------------------------------------------------------------
    // AI question generator
    // ------------------------------------------------------------------

    private JComponent buildGeneratorPage() {
        JPanel page = newPage("AI question generator", "The AI drafts questions - you review them and add the good ones");
        JTextField topic = Theme.textField(18);
        topic.setText("arrays");
        JSpinner count = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
        JComboBox<String> difficulty = new JComboBox<>(StudyService.DIFFICULTIES);
        Banner banner = Theme.banner();
        FlatButton generate = new FlatButton("Generate with AI", FlatButton.PRIMARY);
        FlatButton addSelected = new FlatButton("Add ticked questions to bank", FlatButton.SUCCESS);
        addSelected.setEnabled(false);
        draftModel.setEditableColumn(0);
        JTable draftTable = Theme.table(draftModel);
        draftTable.getColumnModel().getColumn(0).setMaxWidth(60);
        draftTable.getColumnModel().getColumn(1).setPreferredWidth(320);

        JPanel form = Theme.card(new BorderLayout(0, 10));
        form.add(Theme.row(Theme.label("Subject:", Theme.BODY_BOLD, Theme.TEXT), aiSubjectBox,
                Theme.label("  Topic:", Theme.BODY_BOLD, Theme.TEXT), topic), BorderLayout.NORTH);
        form.add(Theme.row(Theme.label("How many:", Theme.BODY_BOLD, Theme.TEXT), count,
                Theme.label("  Difficulty:", Theme.BODY_BOLD, Theme.TEXT), difficulty, generate), BorderLayout.SOUTH);

        JPanel result = Theme.card(new BorderLayout(0, 10));
        result.add(banner, BorderLayout.NORTH);
        result.add(Theme.scroll(draftTable), BorderLayout.CENTER);
        result.add(Theme.row(addSelected), BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(form, BorderLayout.NORTH);
        center.add(result, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);

        generate.addActionListener(e -> {
            int index = aiSubjectBox.getSelectedIndex();
            if (index < 0 || index >= mySubjects.length) {
                Theme.setBanner(banner, Theme.ERROR, "You do not own any subjects yet. Add one in My Subjects first.");
                return;
            }
            String code = mySubjects[index].getCode();
            String topicText = topic.getText();
            int n = (Integer) count.getValue();
            String level = (String) difficulty.getSelectedItem();
            Theme.setBanner(banner, Theme.INFO, "Asking the AI to draft questions...");
            final Question[][] holder = new Question[1][];
            runInBackground(generate, () -> {
                holder[0] = service.generateQuestionsAI(tutor, code, topicText, n, level);
                return "ok";
            }, ok -> {
                showDrafts(holder[0]);
                addSelected.setEnabled(true);
                Theme.setBanner(banner, Theme.SUCCESS, holder[0].length
                        + " draft question(s) from the AI. Untick any you do not want, then add them.");
            }, error -> {
                showDrafts(new Question[0]);
                addSelected.setEnabled(false);
                if (error instanceof AIServiceException) {
                    Theme.setBanner(banner, Theme.WARNING, "AI unavailable - " + Theme.errorText(error)
                            + "\nYou can still write questions yourself on the Add Question page.");
                } else {
                    Theme.setBanner(banner, Theme.ERROR, Theme.errorText(error));
                }
            });
        });

        addSelected.addActionListener(e -> {
            int added = 0;
            try {
                for (int i = 0; i < drafts.length; i++) {
                    if (Boolean.TRUE.equals(draftModel.getValueAt(i, 0))) {
                        service.addDraftQuestion(tutor, drafts[i]);
                        added++;
                    }
                }
                Theme.setBanner(banner, Theme.SUCCESS, added + " AI-generated question(s) added to the question bank.");
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
            showDrafts(new Question[0]);
            addSelected.setEnabled(false);
        });
        return page;
    }

    /** Shows AI drafts in the table, all ticked by default. */
    private void showDrafts(Question[] list) {
        drafts = list;
        Object[][] rows = new Object[list.length][];
        for (int i = 0; i < list.length; i++) {
            Question q = list[i];
            rows[i] = new Object[]{Boolean.TRUE, q.getText(), q.getOption('A'), q.getOption('B'),
                q.getOption('C'), q.getOption('D'), String.valueOf(q.getAnswer())};
        }
        draftModel.setRows(rows);
    }

    // ------------------------------------------------------------------
    // Class report
    // ------------------------------------------------------------------

    private JComponent buildReportPage() {
        JPanel page = newPage("Class results report", "Results of every student in your subjects - saved to the reports folder");
        JTextArea area = Theme.reportArea();
        Banner banner = Theme.banner();
        FlatButton generate = new FlatButton("Generate class report", FlatButton.PRIMARY);
        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.row(generate), BorderLayout.NORTH);
        top.add(banner, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        card.add(Theme.scroll(area), BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(10, 10));
        page.add(card, BorderLayout.CENTER);

        generate.addActionListener(e -> {
            String report = ReportGenerator.buildClassReport(store, tutor);
            String path = ReportGenerator.saveReport("class_" + tutor.getUsername(), report);
            area.setText(report);
            area.setCaretPosition(0);
            Theme.setBanner(banner, path == null ? Theme.ERROR : Theme.SUCCESS,
                    path == null ? "The report could not be saved." : "Report saved to " + path);
        });
        return page;
    }
}
