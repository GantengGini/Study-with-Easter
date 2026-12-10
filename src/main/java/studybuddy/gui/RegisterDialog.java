package studybuddy.gui;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import studybuddy.InvalidInputException;
import studybuddy.StudyBuddyException;

/**
 * Pop-up window where a new student creates their own account.
 */
public class RegisterDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final MainFrame frame;
    private final JTextField usernameField = Theme.textField(20);
    private final JPasswordField passwordField = Theme.passwordField(20);
    private final JPasswordField confirmField = Theme.passwordField(20);
    private final JTextField nameField = Theme.textField(20);
    private final JTextField programmeField = Theme.textField(20);
    private final Banner banner = Theme.banner();
    private String registeredUsername = null;

    /**
     * @param frame main window
     */
    public RegisterDialog(MainFrame frame) {
        super(frame, "Create a student account", true);
        this.frame = frame;

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        content.add(Theme.pageHeader("Create account", "Join StudywithEaster as a student"), BorderLayout.NORTH);
        content.add(Theme.form(
                new String[]{"Username", "Password", "Confirm password", "Full name", "Programme"},
                new JComponent[]{usernameField, passwordField, confirmField, nameField, programmeField}),
                BorderLayout.CENTER);

        FlatButton register = new FlatButton("Create account", FlatButton.PRIMARY);
        FlatButton cancel = new FlatButton("Cancel", FlatButton.SECONDARY);
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(banner, BorderLayout.NORTH);
        south.add(Theme.row(register, cancel), BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);

        register.addActionListener(e -> doRegister());
        cancel.addActionListener(e -> dispose());

        setContentPane(content);
        pack();
        setResizable(false);
        setLocationRelativeTo(frame);
    }

    /** Sends the form to the backend; shows the custom exception if it fails. */
    private void doRegister() {
        try {
            String password = new String(passwordField.getPassword());
            if (!password.equals(new String(confirmField.getPassword()))) {
                throw new InvalidInputException("the two passwords do not match.");
            }
            frame.getService().registerStudent(usernameField.getText(), password,
                    nameField.getText(), programmeField.getText());
            registeredUsername = usernameField.getText().trim();
            dispose();
        } catch (StudyBuddyException e) {
            Theme.setBanner(banner, Theme.ERROR, Theme.errorText(e));
            pack();
        }
    }

    /** @return the new username, or null if the dialog was cancelled */
    public String getRegisteredUsername() {
        return registeredUsername;
    }
}
