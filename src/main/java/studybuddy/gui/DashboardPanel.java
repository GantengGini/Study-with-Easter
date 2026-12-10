package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingWorker;
import studybuddy.StudyBuddyException;
import studybuddy.StudyService;
import studybuddy.User;

/**
 * Abstract parent of the three dashboards (Student, Tutor, Admin).
 * It builds the side menu from user.getFeatureList() (a polymorphic call),
 * the top bar and the page area. Each subclass overrides buildPages() to
 * add its own screens.
 */
public abstract class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_PAGES = 12;

    protected final MainFrame frame;
    protected final StudyService service;
    protected final User user;

    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageArea = new JPanel(pageLayout);
    private final JPanel navPanel = new JPanel();
    private final JLabel pageTitle = Theme.label("", Theme.HEADING, Theme.TEXT);

    // Parallel arrays: page name, side-menu button and refresh action.
    private final String[] pageNames = new String[MAX_PAGES];
    private final FlatButton[] navButtons = new FlatButton[MAX_PAGES];
    private final Runnable[] refreshers = new Runnable[MAX_PAGES];
    private int pageCount = 0;

    /** Work that runs in the background (e.g. an AI request). */
    protected interface BackgroundTask {
        String run() throws StudyBuddyException;
    }

    /** What to do with the result of a background task. */
    protected interface ResultHandler {
        void handle(String result);
    }

    /** What to do when a background task throws a custom exception. */
    protected interface FailureHandler {
        void handle(StudyBuddyException e);
    }

    /**
     * @param frame main window
     * @param user  logged-in user
     */
    protected DashboardPanel(MainFrame frame, User user) {
        this.frame = frame;
        this.service = frame.getService();
        this.user = user;
        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(buildTopBar(), BorderLayout.NORTH);
        pageArea.setBackground(Theme.BG);
        main.add(pageArea, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
    }

    /** Subclasses add their screens here by calling addPage(). */
    protected abstract void buildPages();

    /**
     * Must be called at the end of each subclass constructor: builds the
     * pages, then the side menu from the user's feature list.
     */
    protected final void start() {
        buildPages();
        String[] features = user.getFeatureList();
        for (int i = 0; i < features.length; i++) {
            final String name = features[i];
            int index = indexOf(name);
            if (index < 0) {
                continue;
            }
            FlatButton button = new FlatButton(name, FlatButton.NAV);
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            button.addActionListener(e -> showPage(name));
            navButtons[index] = button;
            navPanel.add(button);
            navPanel.add(Box.createVerticalStrut(4));
        }
        if (features.length > 0) {
            showPage(features[0]);
        }
    }

    /**
     * Registers a screen.
     *
     * @param name      name shown in the side menu (must match getFeatureList)
     * @param page      the screen
     * @param refresher code that reloads the screen's data when it is opened (may be null)
     */
    protected void addPage(String name, JComponent page, Runnable refresher) {
        if (pageCount >= MAX_PAGES) {
            return;
        }
        pageNames[pageCount] = name;
        refreshers[pageCount] = refresher;
        pageCount++;
        pageArea.add(page, name);
    }

    /** @return index of a page name, or -1 */
    private int indexOf(String name) {
        for (int i = 0; i < pageCount; i++) {
            if (pageNames[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** Shows a page, highlights its menu button and refreshes its data. */
    protected void showPage(String name) {
        int index = indexOf(name);
        if (index < 0) {
            return;
        }
        for (int i = 0; i < pageCount; i++) {
            if (navButtons[i] != null) {
                navButtons[i].setNavSelected(i == index);
            }
        }
        pageTitle.setText(name);
        if (refreshers[index] != null) {
            refreshers[index].run();
        }
        pageLayout.show(pageArea, name);
    }

    /** Builds the navy side menu. */
    private JComponent buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.NAVY);
        side.setPreferredSize(new Dimension(230, 10));
        side.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel brand = Theme.label("StudywithEaster", new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD | java.awt.Font.ITALIC, 22), Color.WHITE);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        top.add(brand);
        JLabel role = Theme.label(user.getRole() + " PORTAL", Theme.SMALL, new Color(0x9FB3D1));
        role.setBorder(BorderFactory.createEmptyBorder(2, 7, 20, 0));
        top.add(role);
        navPanel.setOpaque(false);
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        top.add(navPanel);
        side.add(top, BorderLayout.NORTH);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        JPanel who = new JPanel(new BorderLayout());
        who.setOpaque(false);
        who.add(Theme.label(user.getFullName(), Theme.BODY_BOLD, Color.WHITE), BorderLayout.NORTH);
        who.add(Theme.label("@" + user.getUsername(), Theme.SMALL, new Color(0x9FB3D1)), BorderLayout.SOUTH);
        bottom.add(who, BorderLayout.NORTH);
        FlatButton logout = new FlatButton("Log out", FlatButton.SECONDARY);
        logout.addActionListener(e -> frame.logout());
        bottom.add(logout, BorderLayout.SOUTH);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    /** Builds the white bar above the pages. */
    private JComponent buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));
        bar.add(pageTitle, BorderLayout.WEST);
        JLabel ai = service.getAI().isConfigured()
                ? Theme.label("● AI online · " + service.getAI().getModel(), Theme.SMALL, Theme.GREEN)
                : Theme.label("● AI offline · fallback mode", Theme.SMALL, Theme.ORANGE);
        bar.add(ai, BorderLayout.EAST);
        return bar;
    }

    /**
     * Creates an empty page with a heading; the caller fills the CENTER.
     *
     * @return a panel using BorderLayout
     */
    protected JPanel newPage(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setBackground(Theme.BG);
        page.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        page.add(Theme.pageHeader(title, subtitle), BorderLayout.NORTH);
        return page;
    }

    /**
     * Runs slow work (such as an AI request) without freezing the window.
     * The button shows "Please wait..." until the work is finished.
     */
    protected void runInBackground(FlatButton button, BackgroundTask task, ResultHandler onSuccess,
            FailureHandler onFailure) {
        final String oldText = button.getText();
        button.setEnabled(false);
        button.setText("Please wait...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<String, Void>() {
            private String result;
            private StudyBuddyException error;

            @Override
            protected String doInBackground() {
                try {
                    result = task.run();
                } catch (StudyBuddyException e) {
                    error = e;
                }
                return result;
            }

            @Override
            protected void done() {
                button.setEnabled(true);
                button.setText(oldText);
                setCursor(Cursor.getDefaultCursor());
                if (error != null) {
                    onFailure.handle(error);
                } else {
                    onSuccess.handle(result);
                }
            }
        }.execute();
    }

    /** Shows a caught custom exception in a dialog. */
    protected void showError(StudyBuddyException e) {
        Theme.showError(this, e);
    }

    /**
     * Builds the "Account" page shared by every role (change password).
     */
    protected JComponent buildAccountPage() {
        JPanel page = newPage("My account", "View your profile and change your password");
        JPasswordField current = Theme.passwordField(20);
        JPasswordField newPassword = Theme.passwordField(20);
        JPasswordField confirm = Theme.passwordField(20);
        Banner banner = Theme.banner();
        FlatButton save = new FlatButton("Change password", FlatButton.PRIMARY);

        JPanel card = Theme.card(new BorderLayout(0, 14));
        JPanel profile = Theme.form(new String[]{"Username", "Full name", "Role", "Details"},
                new JComponent[]{Theme.label(user.getUsername()), Theme.label(user.getFullName()),
                    Theme.label(user.getRole()), Theme.label(user.getDetails())});
        card.add(profile, BorderLayout.NORTH);
        JPanel pw = new JPanel(new BorderLayout(0, 10));
        pw.setOpaque(false);
        pw.add(Theme.label("Change password", Theme.HEADING, Theme.NAVY), BorderLayout.NORTH);
        pw.add(Theme.form(new String[]{"Current password", "New password", "Confirm new password"},
                new JComponent[]{current, newPassword, confirm}), BorderLayout.CENTER);
        pw.add(Theme.row(save), BorderLayout.SOUTH);
        card.add(pw, BorderLayout.CENTER);
        card.add(banner, BorderLayout.SOUTH);

        save.addActionListener(e -> {
            try {
                service.changePassword(user, new String(current.getPassword()),
                        new String(newPassword.getPassword()), new String(confirm.getPassword()));
                Theme.setBanner(banner, Theme.SUCCESS, "Password changed successfully.");
                current.setText("");
                newPassword.setText("");
                confirm.setText("");
            } catch (StudyBuddyException ex) {
                Theme.setBanner(banner, Theme.ERROR, Theme.errorText(ex));
            }
        });

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        page.add(holder, BorderLayout.CENTER);
        return page;
    }
}
