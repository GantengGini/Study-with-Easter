package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import studybuddy.DataStore;
import studybuddy.ReportGenerator;
import studybuddy.StudyBuddyException;
import studybuddy.StudyService;
import studybuddy.Subject;
import studybuddy.Tutor;
import studybuddy.User;

/**
 * Admin screens: users, subjects, system report, AI log and account.
 */
public class AdminDashboard extends DashboardPanel {

    private static final long serialVersionUID = 1L;

    private final DataStore store;

    private final ArrayTableModel userModel = new ArrayTableModel("Username", "Full name", "Role", "Programme / Department");
    private final JTable userTable = Theme.table(userModel);
    private User[] shownUsers = new User[0];

    private final ArrayTableModel subjectModel = new ArrayTableModel("Code", "Name", "Tutor", "Questions");
    private final JTable subjectTable = Theme.table(subjectModel);
    private final JComboBox<String> tutorBox = new JComboBox<>();
    private Subject[] shownSubjects = new Subject[0];
    private Tutor[] tutors = new Tutor[0];

    private final JTextArea logArea = Theme.reportArea();

    /**
     * @param frame main window
     * @param admin logged-in admin
     */
    public AdminDashboard(MainFrame frame, User admin) {
        super(frame, admin);
        this.store = frame.getService().getStore();
        start();
    }

    @Override
    protected void buildPages() {
        addPage("Users", buildUsersPage(), this::refreshUsers);
        addPage("Subjects", buildSubjectsPage(), this::refreshSubjects);
        addPage("System Report", buildReportPage(), null);
        addPage("AI Log", buildLogPage(), this::refreshLog);
        addPage("Account", buildAccountPage(), null);
    }

    // ------------------------------------------------------------------
    // Users
    // ------------------------------------------------------------------

    private JComponent buildUsersPage() {
        JPanel page = newPage("User accounts", "Create, delete and reset passwords for every account");
        Banner banner = Theme.banner();
        FlatButton delete = new FlatButton("Delete selected", FlatButton.DANGER);
        FlatButton reset = new FlatButton("Reset password", FlatButton.SECONDARY);

        JPanel tableCard = Theme.card(new BorderLayout(0, 10));
        tableCard.add(banner, BorderLayout.NORTH);
        tableCard.add(Theme.scroll(userTable), BorderLayout.CENTER);
        tableCard.add(Theme.row(delete, reset), BorderLayout.SOUTH);

        JComboBox<String> role = new JComboBox<>(StudyService.ROLES);
        JTextField username = Theme.textField(14);
        JPasswordField password = Theme.passwordField(14);
        JTextField fullName = Theme.textField(14);
        JTextField extra = Theme.textField(14);
        FlatButton create = new FlatButton("Create account", FlatButton.PRIMARY);

        JPanel formCard = Theme.card(new BorderLayout(0, 10));
        formCard.setPreferredSize(new Dimension(340, 10));
        formCard.add(Theme.label("Create an account", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        JPanel fields = Theme.form(new String[]{"Role", "Username", "Password", "Full name", "Programme / Dept."},
                new JComponent[]{role, username, password, fullName, extra});
        JPanel formBody = new JPanel(new BorderLayout(0, 10));
        formBody.setOpaque(false);
        formBody.add(fields, BorderLayout.NORTH);
        formBody.add(Theme.row(create), BorderLayout.CENTER);
        formCard.add(formBody, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(14, 0));
        center.setOpaque(false);
        center.add(tableCard, BorderLayout.CENTER);
        center.add(formCard, BorderLayout.EAST);
        page.add(center, BorderLayout.CENTER);

        role.addActionListener(e -> extra.setEnabled(!"ADMIN".equals(role.getSelectedItem())));

        create.addActionListener(e -> {
            try {
                User u = service.createUser((String) role.getSelectedItem(), username.getText(),
                        new String(password.getPassword()), fullName.getText(), extra.isEnabled() ? extra.getText() : "-");
                Theme.setBanner(banner, Theme.SUCCESS, u.getRole() + " account '" + u.getUsername() + "' created.");
                username.setText("");
                password.setText("");
                fullName.setText("");
                extra.setText("");
                refreshUsers();
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });

        delete.addActionListener(e -> {
            User selected = selectedUser(banner);
            if (selected == null) {
                return;
            }
            try {
                service.checkCanDeleteUser(user, selected.getUsername());
                if (!Theme.confirm(this, "Delete account '" + selected.getUsername() + "'? Their quiz history is kept.")) {
                    return;
                }
                service.deleteUser(user, selected.getUsername());
                Theme.setBanner(banner, Theme.SUCCESS, "Account '" + selected.getUsername() + "' deleted.");
                refreshUsers();
            } catch (StudyBuddyException ex) {
                // PermissionDeniedException: own account, last admin, or tutor who still owns subjects.
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });

        reset.addActionListener(e -> {
            User selected = selectedUser(banner);
            if (selected == null) {
                return;
            }
            JPasswordField field = Theme.passwordField(16);
            int ok = JOptionPane.showConfirmDialog(this, field, "New password for " + selected.getUsername(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                service.resetPassword(selected.getUsername(), new String(field.getPassword()));
                Theme.setBanner(banner, Theme.SUCCESS, "Password for '" + selected.getUsername() + "' has been reset.");
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });
        return page;
    }

    /** @return the user selected in the table, or null (with a hint) */
    private User selectedUser(Banner banner) {
        int row = userTable.getSelectedRow();
        if (row < 0 || row >= shownUsers.length) {
            Theme.setBanner(banner, Theme.INFO, "Select a user in the table first.");
            return null;
        }
        return shownUsers[row];
    }

    private void refreshUsers() {
        shownUsers = new User[store.getUserCount()];
        Object[][] rows = new Object[store.getUserCount()][];
        for (int i = 0; i < store.getUserCount(); i++) {
            User u = store.getUser(i);
            shownUsers[i] = u;
            rows[i] = new Object[]{u.getUsername(), u.getFullName(), u.getRole(), u.getDetails()};
        }
        userModel.setRows(rows);
    }

    // ------------------------------------------------------------------
    // Subjects
    // ------------------------------------------------------------------

    private JComponent buildSubjectsPage() {
        JPanel page = newPage("Subjects", "Reassign subjects to tutors or delete them (questions are deleted too)");
        Banner banner = Theme.banner();
        FlatButton reassign = new FlatButton("Reassign selected", FlatButton.PRIMARY);
        FlatButton delete = new FlatButton("Delete selected", FlatButton.DANGER);

        JPanel card = Theme.card(new BorderLayout(0, 10));
        card.add(banner, BorderLayout.NORTH);
        card.add(Theme.scroll(subjectTable), BorderLayout.CENTER);
        card.add(Theme.row(Theme.label("New tutor:", Theme.BODY_BOLD, Theme.TEXT), tutorBox, reassign, delete),
                BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);

        reassign.addActionListener(e -> {
            int row = subjectTable.getSelectedRow();
            int t = tutorBox.getSelectedIndex();
            if (row < 0 || t < 0) {
                Theme.setBanner(banner, Theme.INFO, "Select a subject and a tutor first.");
                return;
            }
            try {
                service.reassignSubject(shownSubjects[row].getCode(), tutors[t].getUsername());
                Theme.setBanner(banner, Theme.SUCCESS, shownSubjects[row].getCode() + " is now taught by "
                        + tutors[t].getFullName() + ".");
                refreshSubjects();
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });

        delete.addActionListener(e -> {
            int row = subjectTable.getSelectedRow();
            if (row < 0) {
                Theme.setBanner(banner, Theme.INFO, "Select a subject first.");
                return;
            }
            Subject s = shownSubjects[row];
            if (!Theme.confirm(this, "Delete " + s + " and its " + store.countQuestions(s.getCode()) + " question(s)?")) {
                return;
            }
            try {
                service.deleteSubject(s.getCode());
                Theme.setBanner(banner, Theme.SUCCESS, s.getCode() + " deleted.");
                refreshSubjects();
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });
        return page;
    }

    private void refreshSubjects() {
        shownSubjects = store.getAllSubjects();
        Object[][] rows = new Object[shownSubjects.length][];
        for (int i = 0; i < shownSubjects.length; i++) {
            Subject s = shownSubjects[i];
            rows[i] = new Object[]{s.getCode(), s.getName(), s.getTutorUsername(), store.countQuestions(s.getCode())};
        }
        subjectModel.setRows(rows);
        tutors = service.getAllTutors();
        tutorBox.removeAllItems();
        for (int i = 0; i < tutors.length; i++) {
            tutorBox.addItem(tutors[i].getUsername() + " - " + tutors[i].getFullName());
        }
    }

    // ------------------------------------------------------------------
    // Report and AI log
    // ------------------------------------------------------------------

    private JComponent buildReportPage() {
        JPanel page = newPage("System summary report", "Overview of users, subjects, questions and quizzes - saved to the reports folder");
        JTextArea area = Theme.reportArea();
        Banner banner = Theme.banner();
        FlatButton generate = new FlatButton("Generate system report", FlatButton.PRIMARY);
        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(Theme.row(generate), BorderLayout.NORTH);
        top.add(banner, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        card.add(Theme.scroll(area), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);

        generate.addActionListener(e -> {
            String report = ReportGenerator.buildSystemReport(store);
            String path = ReportGenerator.saveReport("system", report);
            area.setText(report);
            area.setCaretPosition(0);
            Theme.setBanner(banner, path == null ? Theme.ERROR : Theme.SUCCESS,
                    path == null ? "The report could not be saved." : "Report saved to " + path);
        });
        return page;
    }

    private JComponent buildLogPage() {
        JPanel page = newPage("AI log", "Every AI reply shown to a user is recorded in data/ai_log.txt");
        FlatButton refresh = new FlatButton("Refresh", FlatButton.SECONDARY);
        JPanel card = Theme.card(new BorderLayout(0, 10));
        card.add(Theme.row(refresh), BorderLayout.NORTH);
        card.add(Theme.scroll(logArea), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        refresh.addActionListener(e -> refreshLog());
        return page;
    }

    private void refreshLog() {
        logArea.setText(ReportGenerator.readRecentAILog(200));
        logArea.setCaretPosition(0);
    }
}
