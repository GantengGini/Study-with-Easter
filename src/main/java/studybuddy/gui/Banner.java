package studybuddy.gui;

import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * A coloured message box (info, success, warning or error) that wraps long
 * text over several lines. Used to show results and caught exceptions.
 */
public class Banner extends JTextArea {

    private static final long serialVersionUID = 1L;

    /** Creates a hidden banner. */
    public Banner() {
        setEditable(false);
        setFocusable(false);
        setLineWrap(true);
        setWrapStyleWord(true);
        setFont(Theme.BODY);
        setOpaque(true);
        setColumns(20);
        setVisible(false);
        setAlignmentX(LEFT_ALIGNMENT);
    }

    /**
     * Shows a message.
     *
     * @param type    Theme.INFO, SUCCESS, WARNING or ERROR
     * @param message text (may contain line breaks)
     */
    public void showMessage(int type, String message) {
        Color fg;
        Color bg;
        switch (type) {
            case Theme.SUCCESS:
                fg = Theme.GREEN;
                bg = Theme.GREEN_BG;
                break;
            case Theme.WARNING:
                fg = Theme.ORANGE;
                bg = Theme.ORANGE_BG;
                break;
            case Theme.ERROR:
                fg = Theme.RED;
                bg = Theme.RED_BG;
                break;
            default:
                fg = Theme.BLUE;
                bg = Theme.BLUE_BG;
        }
        setForeground(fg);
        setBackground(bg);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(fg),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        setText(message);
        setVisible(true);
        relayout();
    }

    /** Hides the banner. */
    public void clear() {
        setVisible(false);
        relayout();
    }

    /** Recalculates the wrapped height once the real width is known. */
    private void relayout() {
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> {
            revalidate();
            repaint();
        });
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
