package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.Border;

/**
 * NEW: a password box with an eye button inside it (like modern login pages).
 *  - Click the eye: the password becomes visible (open eye).
 *  - Click it again: the password is hidden (eye with a slash).
 * It wraps a normal JPasswordField (see getPasswordField()), so the existing login code
 * that reads loginPass.getPassword() keeps working whether the text is shown or hidden.
 * The eye icons are drawn with Java2D, so no image files are needed.
 */
public class PasswordToggleField extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JPasswordField field = new JPasswordField();
    private final EyeButton eye = new EyeButton();
    private final char hiddenEchoChar;   // the dot/star shown while the password is hidden
    private boolean passwordVisible = false;

    public PasswordToggleField() {
        super(new BorderLayout());
        hiddenEchoChar = field.getEchoChar();

        // Same look as the other text boxes: thin border that turns blue and thicker on focus.
        // The border belongs to this panel, so the eye button sits INSIDE the box.
        Border normal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SertifiKapGUI.LINE, 1),
                BorderFactory.createEmptyBorder(1, 1, 1, 1));
        Border focused = BorderFactory.createLineBorder(SertifiKapGUI.BLUE, 2);
        setOpaque(true);
        setBackground(Color.WHITE);
        setBorder(normal);

        field.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 4));
        field.setBackground(Color.WHITE);
        field.setFont(field.getFont().deriveFont(14f));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { setBorder(focused); }
            @Override public void focusLost(FocusEvent e) { setBorder(normal); }
        });

        eye.addActionListener(e -> setPasswordVisible(!passwordVisible));
        add(field, BorderLayout.CENTER);
        add(eye, BorderLayout.EAST);
        updateEye();
    }

    // The real password box (the login code reads the typed password from it).
    public JPasswordField getPasswordField() { return field; }

    // The eye button (exposed so it can be clicked from tests).
    public JButton getToggleButton() { return eye; }

    public boolean isPasswordVisible() { return passwordVisible; }

    // Shows (true) or hides (false) the typed password. The typed text is never changed.
    public void setPasswordVisible(boolean visible) {
        passwordVisible = visible;
        // echo char 0 means "show the real characters"
        field.setEchoChar(visible ? (char) 0 : hiddenEchoChar);
        updateEye();
    }

    // Hides the password again (used when the login screen is opened or the login succeeds).
    public void hidePassword() { setPasswordVisible(false); }

    // Lets the caller react to ENTER pressed inside the password box.
    public void addActionListener(ActionListener l) { field.addActionListener(l); }

    private void updateEye() {
        eye.setToolTipText(passwordVisible ? "Hide password" : "Show password");
        eye.repaint();
    }

    /** The eye button: open eye = password is visible, slashed eye = password is hidden. */
    private class EyeButton extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean over;

        EyeButton() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);  // clicking the eye keeps the cursor inside the password box
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder());
            setPreferredSize(new Dimension(40, 34));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { over = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            // The icon is drawn on a 24 x 24 grid and centered in the button.
            g2.translate((getWidth() - 24) / 2.0, (getHeight() - 24) / 2.0);
            Color c = over ? SertifiKapGUI.NAVY : SertifiKapGUI.MUTED;

            // Outline of the eye (an almond shape) and the pupil.
            Path2D outline = new Path2D.Double();
            outline.moveTo(2, 12);
            outline.quadTo(12, 2, 22, 12);
            outline.quadTo(12, 22, 2, 12);
            outline.closePath();
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(c);
            g2.draw(outline);
            g2.fill(new Ellipse2D.Double(8.5, 8.5, 7, 7));

            // "Eye-off": a diagonal slash (with a white edge so it cuts the eye cleanly).
            if (!passwordVisible) {
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(Color.WHITE);
                g2.drawLine(5, 20, 19, 4);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(c);
                g2.drawLine(5, 20, 19, 4);
            }
            g2.dispose();
        }
    }
}
