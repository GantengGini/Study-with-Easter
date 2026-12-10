package studybuddy.gui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import studybuddy.Student;
import studybuddy.StudyService;
import studybuddy.Tutor;
import studybuddy.User;

/**
 * The main application window (Swing frontend). It switches between the
 * login screen and the dashboard of the logged-in user with a CardLayout.
 * Every button in the GUI calls a method of the Java backend (StudyService),
 * so all processing happens in the backend.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final StudyService service;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LoginPanel loginPanel;
    private DashboardPanel dashboard;

    /**
     * Creates and shows the window on the Swing event thread.
     *
     * @param service the backend
     */
    public static void launch(StudyService service) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame(service).setVisible(true);
        });
    }

    /**
     * @param service the backend used by every screen
     */
    public MainFrame(StudyService service) {
        super("StudywithEaster - AI Study Companion");
        this.service = service;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });
        loginPanel = new LoginPanel(this);
        root.add(loginPanel, "login");
        setContentPane(root);
        setMinimumSize(new Dimension(1100, 720));
        setSize(1200, 780);
        setLocationRelativeTo(null);
    }

    public StudyService getService() {
        return service;
    }

    /**
     * Opens the dashboard for the logged-in user. The correct dashboard is
     * chosen from the user's subclass (Student, Tutor or Admin).
     *
     * @param user the user who just logged in
     */
    public void showDashboard(User user) {
        if (dashboard != null) {
            root.remove(dashboard);
        }
        if (user instanceof Student) {
            dashboard = new StudentDashboard(this, (Student) user);
        } else if (user instanceof Tutor) {
            dashboard = new TutorDashboard(this, (Tutor) user);
        } else {
            dashboard = new AdminDashboard(this, user);
        }
        root.add(dashboard, "dashboard");
        cards.show(root, "dashboard");
        setTitle("StudywithEaster - " + user.getFullName() + " (" + user.getRole() + ")");
    }

    /** Logs out and returns to the login screen. */
    public void logout() {
        service.logout();
        if (dashboard != null) {
            root.remove(dashboard);
            dashboard = null;
        }
        loginPanel.reset();
        cards.show(root, "login");
        setTitle("StudywithEaster - AI Study Companion");
    }

    /** Saves all data and closes the program. */
    public void exitApp() {
        service.getStore().saveAll();
        dispose();
        System.exit(0);
    }
}
