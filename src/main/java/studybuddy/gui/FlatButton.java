package studybuddy.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * A flat, rounded button drawn by hand so it looks the same on Windows and
 * macOS. Styles: primary, secondary, danger, success and side-menu (nav).
 */
public class FlatButton extends JButton {

    private static final long serialVersionUID = 1L;

    public static final int PRIMARY = 0;
    public static final int SECONDARY = 1;
    public static final int DANGER = 2;
    public static final int SUCCESS = 3;
    public static final int NAV = 4;

    private final int style;
    private boolean hover = false;
    private boolean navSelected = false;

    /**
     * @param text  button text
     * @param style one of PRIMARY, SECONDARY, DANGER, SUCCESS, NAV
     */
    public FlatButton(String text, int style) {
        super(text);
        this.style = style;
        setFont(Theme.BODY_BOLD);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        if (style == NAV) {
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    /** Marks a side-menu button as the current page. */
    public void setNavSelected(boolean selected) {
        this.navSelected = selected;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Color bg;
        Color fg = Color.WHITE;
        switch (style) {
            case SECONDARY:
                bg = hover ? new Color(0xD9E2EF) : new Color(0xE8EDF5);
                fg = Theme.NAVY;
                break;
            case DANGER:
                bg = hover ? new Color(0xA61E1E) : Theme.RED;
                break;
            case SUCCESS:
                bg = hover ? new Color(0x1F6A23) : Theme.GREEN;
                break;
            case NAV:
                bg = navSelected ? Theme.BLUE : (hover ? new Color(0x2B4A7E) : null);
                fg = navSelected || hover ? Color.WHITE : new Color(0xC9D4E5);
                break;
            default:
                bg = hover ? Theme.BLUE : Theme.NAVY;
        }
        if (!isEnabled()) {
            bg = new Color(0xB8C2D0);
            fg = Color.WHITE;
        }
        if (bg != null) {
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        }

        g2.setFont(getFont());
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(getText());
        int x = (style == NAV) ? getInsets().left : (getWidth() - textWidth) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(getText(), x, y);
        g2.dispose();
    }
}
