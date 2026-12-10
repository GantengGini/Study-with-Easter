package studybuddy.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import studybuddy.StudyBuddyException;

/**
 * Colours, fonts and small factory methods that give every screen the same
 * look. All GUI classes build their components through this class.
 */
public final class Theme {

    public static final Color NAVY = new Color(0x1F3864);
    public static final Color NAVY_DARK = new Color(0x172B4D);
    public static final Color BLUE = new Color(0x2E75B6);
    public static final Color BG = new Color(0xF3F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xDDE3EC);
    public static final Color TEXT = new Color(0x1E293B);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color GREEN = new Color(0x2E7D32);
    public static final Color GREEN_BG = new Color(0xE8F5E9);
    public static final Color ORANGE = new Color(0xB45309);
    public static final Color ORANGE_BG = new Color(0xFFF4E0);
    public static final Color RED = new Color(0xC62828);
    public static final Color RED_BG = new Color(0xFDECEC);
    public static final Color BLUE_BG = new Color(0xE8F1FB);

    public static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 24);
    public static final Font HEADING = new Font(Font.SANS_SERIF, Font.BOLD, 17);
    public static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    /** Banner types. */
    public static final int INFO = 0;
    public static final int SUCCESS = 1;
    public static final int WARNING = 2;
    public static final int ERROR = 3;

    private Theme() {
    }

    /** Installs the Nimbus look and feel with StudywithEaster colours. */
    public static void install() {
        try {
            UIManager.put("nimbusBase", NAVY);
            UIManager.put("nimbusBlueGrey", new Color(0xC9D3E0));
            UIManager.put("nimbusFocus", BLUE);
            UIManager.put("nimbusSelectionBackground", BLUE);
            UIManager.put("control", BG);
            UIManager.put("text", TEXT);
            UIManager.put("defaultFont", BODY);
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if (info.getName().equals("Nimbus")) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // If Nimbus is not available the default look and feel is used.
        }
    }

    /** @return a label with the given font and colour */
    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** @return a plain body-text label */
    public static JLabel label(String text) {
        return label(text, BODY, TEXT);
    }

    /** @return a single-line text field */
    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(BODY);
        return field;
    }

    /** @return a password field */
    public static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        field.setFont(BODY);
        return field;
    }

    /** @return a wrapped multi-line text area */
    public static JTextArea textArea(int rows, boolean editable) {
        JTextArea area = new JTextArea(rows, 30);
        area.setFont(BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(editable);
        area.setMargin(new Insets(10, 12, 10, 12));
        area.setBackground(editable ? Color.WHITE : new Color(0xFBFCFE));
        return area;
    }

    /** @return a read-only monospaced text area for reports and logs */
    public static JTextArea reportArea() {
        JTextArea area = textArea(20, false);
        area.setFont(MONO);
        area.setLineWrap(false);
        return area;
    }

    /** @return a scroll pane with a light border */
    public static JScrollPane scroll(Component view) {
        JScrollPane pane = new JScrollPane(view);
        pane.setBorder(BorderFactory.createLineBorder(BORDER));
        pane.getViewport().setBackground(Color.WHITE);
        return pane;
    }

    /** @return a white rounded-looking card panel with padding */
    public static JPanel card(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(CARD);
        panel.setBorder(cardBorder());
        return panel;
    }

    /** @return the border used by cards */
    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18));
    }

    /** @return a styled table using the given model */
    public static JTable table(ArrayTableModel model) {
        JTable table = new JTable(model);
        table.setFont(BODY);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        DefaultTableCellRenderer header = new DefaultTableCellRenderer();
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setFont(BODY_BOLD);
        header.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setHeaderRenderer(header);
        }
        table.getTableHeader().setPreferredSize(new Dimension(10, 32));
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    /**
     * Builds a two-column form: labels on the left, fields on the right.
     *
     * @param labels field labels
     * @param fields input components (same length as labels)
     * @return the form panel
     */
    public static JPanel form(String[] labels, JComponent[] fields) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 0, 5, 10);
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            c.anchor = GridBagConstraints.WEST;
            panel.add(label(labels[i], BODY_BOLD, TEXT), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fields[i], c);
        }
        return panel;
    }

    /** @return a horizontal row of components with small gaps */
    public static JPanel row(Component... items) {
        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        for (int i = 0; i < items.length; i++) {
            panel.add(items[i]);
        }
        return panel;
    }

    /** @return a status banner (hidden until a message is set) */
    public static Banner banner() {
        return new Banner();
    }

    /**
     * Shows a coloured message in a banner.
     *
     * @param type INFO, SUCCESS, WARNING or ERROR
     */
    public static void setBanner(Banner banner, int type, String message) {
        banner.showMessage(type, message);
    }

    /** Hides a banner. */
    public static void clearBanner(Banner banner) {
        banner.clear();
    }

    /** @return the banner text for a caught custom exception */
    public static String errorText(StudyBuddyException e) {
        return e.getClass().getSimpleName() + ": " + e.getMessage();
    }

    /** Shows a caught custom exception in an error dialog (title = exception class). */
    public static void showError(Component parent, StudyBuddyException e) {
        JOptionPane.showMessageDialog(parent, e.getMessage(), e.getClass().getSimpleName(),
                JOptionPane.ERROR_MESSAGE);
    }

    /** Shows an information dialog. */
    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "StudywithEaster", JOptionPane.INFORMATION_MESSAGE);
    }

    /** @return true if the user clicked Yes */
    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Escapes text for use inside an HTML label. */
    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "\n");
    }

    /** @return a panel with a page heading and grey subtitle */
    public static JPanel pageHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(label(title, TITLE, NAVY), BorderLayout.NORTH);
        header.add(label(subtitle, BODY, MUTED), BorderLayout.SOUTH);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        return header;
    }
}
