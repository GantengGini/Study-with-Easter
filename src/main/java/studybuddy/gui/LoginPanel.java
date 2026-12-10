package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import studybuddy.AuthenticationException;
import studybuddy.StudyService;
import studybuddy.User;

/**
 * Login screen: brand panel on the left, login form on the right.
 * Business rule: after 3 failed logins the form is locked for 15 seconds.
 */
public class LoginPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_TRIES = 3;

    private final MainFrame frame;
    private final JTextField usernameField = Theme.textField(18);
    private final JPasswordField passwordField = Theme.passwordField(18);
    private final Banner banner = Theme.banner();
    private final FlatButton loginButton = new FlatButton("Log in", FlatButton.PRIMARY);
    private int failedTries = 0;

    /**
     * @param frame main window
     */
    public LoginPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new GridLayout(1, 2));
        add(buildBrandPanel());
        add(buildFormPanel());
    }

    /** Left side: app name, features and SDG badge on a navy gradient. */
    private JComponent buildBrandPanel() {
        JPanel brand = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, Theme.NAVY_DARK, getWidth(), getHeight(), Theme.BLUE));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createEmptyBorder(70, 60, 50, 50));

        brand.add(Theme.label("StudywithEaster", new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD | java.awt.Font.ITALIC, 44), Color.WHITE));
        brand.add(Box.createVerticalStrut(8));
        brand.add(Theme.label("Your AI-powered study companion", Theme.HEADING, new Color(0xDCE6F5)));
        brand.add(Box.createVerticalStrut(40));
        String[] features = {
            "Practise with quizzes and get instant feedback",
            "Ask the AI tutor to explain any concept",
            "AI explains every answer you got wrong",
            "Personalised study plan from your results",
            "Tutors build question banks with AI help"
        };
        for (int i = 0; i < features.length; i++) {
            brand.add(Theme.label("•  " + features[i], Theme.BODY, Color.WHITE));
            brand.add(Box.createVerticalStrut(12));
        }
        brand.add(Box.createVerticalGlue());

        JLabel sdg = Theme.label("  SDG 4 · Quality Education  ", Theme.BODY_BOLD, Color.WHITE);
        sdg.setOpaque(true);
        sdg.setBackground(new Color(0xC5192D)); // official SDG 4 red
        sdg.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        brand.add(sdg);
        brand.add(Box.createVerticalStrut(14));
        brand.add(Theme.label("WIX1002 FOP Hackathon · Team Seia n friends", Theme.SMALL, new Color(0xDCE6F5)));
        return brand;
    }

    /** Right side: the login form. */
    private JComponent buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Theme.BG);

        JPanel card = Theme.card(new BorderLayout(0, 14));
        card.setPreferredSize(new Dimension(440, 480));

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(Theme.label("Welcome back", Theme.TITLE, Theme.NAVY), BorderLayout.NORTH);
        top.add(Theme.label("Log in to continue learning", Theme.BODY, Theme.MUTED), BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);

        JPanel middle = new JPanel();
        middle.setOpaque(false);
        middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
        JPanel fields = Theme.form(new String[]{"Username", "Password"}, new JComponent[]{usernameField, passwordField});
        fields.setAlignmentX(LEFT_ALIGNMENT);
        middle.add(fields);
        middle.add(Box.createVerticalStrut(10));
        loginButton.setAlignmentX(LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        middle.add(loginButton);
        middle.add(Box.createVerticalStrut(8));
        FlatButton registerButton = new FlatButton("New student? Create an account", FlatButton.SECONDARY);
        registerButton.setAlignmentX(LEFT_ALIGNMENT);
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        middle.add(registerButton);
        middle.add(Box.createVerticalStrut(12));
        banner.setAlignmentX(LEFT_ALIGNMENT);
        middle.add(banner);
        card.add(middle, BorderLayout.CENTER);

        StudyService service = frame.getService();
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        JLabel aiStatus = service.getAI().isConfigured()
                ? Theme.label("● AI online (" + service.getAI().getModel() + ")", Theme.SMALL, Theme.GREEN)
                : Theme.label("● AI offline - no API key in config.txt (fallback mode)", Theme.SMALL, Theme.ORANGE);
        bottom.add(aiStatus, BorderLayout.NORTH);
        bottom.add(Theme.label("<html>Demo accounts:\nadmin / admin123 &nbsp;&middot;&nbsp; tutor1 / tutor123 &nbsp;&middot;&nbsp; student1 / student123</html>",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);

        outer.add(card);

        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        registerButton.addActionListener(e -> {
            RegisterDialog dialog = new RegisterDialog(frame);
            dialog.setVisible(true);
            if (dialog.getRegisteredUsername() != null) {
                usernameField.setText(dialog.getRegisteredUsername());
                passwordField.setText("");
                Theme.setBanner(banner, Theme.SUCCESS, "Account created. Please log in.");
                passwordField.requestFocusInWindow();
            }
        });
        return outer;
    }

    /** Calls the backend login; shows the AuthenticationException if it fails. */
    private void doLogin() {
        try {
            User user = frame.getService().login(usernameField.getText(), new String(passwordField.getPassword()));
            failedTries = 0;
            frame.showDashboard(user);
        } catch (AuthenticationException e) {
            failedTries++;
            passwordField.setText("");
            if (failedTries >= MAX_TRIES) {
                lockForSeconds(15);
            } else {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(e)
                        + " (" + (MAX_TRIES - failedTries) + " attempt(s) left)");
            }
        }
    }

    /** Disables the login button for a number of seconds after too many failures. */
    private void lockForSeconds(int seconds) {
        loginButton.setEnabled(false);
        Theme.setBanner(banner, Theme.ERROR, "Too many failed attempts. Login is locked for " + seconds + " seconds.");
        Timer timer = new Timer(seconds * 1000, e -> {
            failedTries = 0;
            loginButton.setEnabled(true);
            Theme.setBanner(banner, Theme.INFO, "You can try to log in again.");
        });
        timer.setRepeats(false);
        timer.start();
    }

    /** Clears the form after logout. */
    public void reset() {
        passwordField.setText("");
        Theme.setBanner(banner, Theme.INFO, "You have been logged out.");
    }
}
