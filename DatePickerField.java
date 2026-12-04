package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.Border;

import utilities.Validator;

/**
 * NEW: the pick-up date box. It looks like the other form fields; clicking it (or the calendar
 * icon) opens a CalendarPanel in a small popup. The resident never types the date.
 * The date can be read with getSelectedDate().
 */
public class DatePickerField extends JPanel {
    private static final long serialVersionUID = 1L;

    private final Supplier<LocalDate> earliest;
    private final Supplier<LocalDate> latest;
    private final Predicate<LocalDate> allowed;
    private final JLabel text = new JLabel();
    private final IconButton icon = new IconButton();
    private JPopupMenu popup;
    private LocalDate selected;
    private Consumer<LocalDate> listener;

    // The default rules are the system's pick-up rules: tomorrow up to 30 days ahead, no holidays.
    public DatePickerField() {
        this(Validator::earliestPickUpDate, Validator::latestPickUpDate, d -> !utilities.Holidays.isHoliday(d));
    }

    public DatePickerField(Supplier<LocalDate> earliest, Supplier<LocalDate> latest, Predicate<LocalDate> allowed) {
        super(new BorderLayout());
        this.earliest = earliest;
        this.latest = latest;
        this.allowed = allowed;

        // Same look as the other fields: thin border, blue and thicker when it has focus.
        Border normal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SertifiKapGUI.LINE, 1),
                BorderFactory.createEmptyBorder(1, 1, 1, 1));
        Border focused = BorderFactory.createLineBorder(SertifiKapGUI.BLUE, 2);
        setOpaque(true);
        setBackground(Color.WHITE);
        setBorder(normal);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        text.setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 4));
        text.setFont(text.getFont().deriveFont(Font.PLAIN, 14f));
        updateText();
        add(text, BorderLayout.CENTER);
        add(icon, BorderLayout.EAST);

        icon.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { setBorder(focused); }
            @Override public void focusLost(FocusEvent e) { setBorder(normal); }
        });
        icon.addActionListener(e -> togglePopup());
        MouseAdapter openOnClick = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { icon.requestFocusInWindow(); togglePopup(); }
        };
        addMouseListener(openOnClick);
        text.addMouseListener(openOnClick);
    }

    public LocalDate getSelectedDate() { return selected; }

    // Sets (or clears, with null) the chosen date.
    public void setSelectedDate(LocalDate date) {
        selected = date;
        updateText();
    }

    // Called every time the resident picks a date.
    public void setDateListener(Consumer<LocalDate> listener) { this.listener = listener; }

    // Re-checks the chosen date against today's rules (for example after midnight or when the
    // screen is opened again) and clears it if it can no longer be chosen.
    public void refreshRange() {
        if (selected != null && (selected.isBefore(earliest.get()) || selected.isAfter(latest.get())
                || !allowed.test(selected))) {
            setSelectedDate(null);
        }
    }

    public JButton getCalendarButton() { return icon; }

    // A calendar showing the current choice (used by the popup and by tests).
    public CalendarPanel createCalendar(Consumer<LocalDate> onPick) {
        return new CalendarPanel(earliest, latest, allowed, selected, onPick);
    }

    private void togglePopup() {
        if (popup != null && popup.isVisible()) {
            popup.setVisible(false);
            return;
        }
        popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createEmptyBorder());
        popup.add(createCalendar(d -> {
            setSelectedDate(d);
            popup.setVisible(false);
            if (listener != null) listener.accept(d);
        }));
        popup.show(this, 0, getHeight() + 2);
    }

    private void updateText() {
        if (selected == null) {
            text.setText("Click to choose a date");
            text.setForeground(SertifiKapGUI.MUTED);
        } else {
            text.setText(selected.format(Validator.PICKUP_FMT));
            text.setForeground(SertifiKapGUI.NAVY);
        }
    }

    /** The little calendar icon on the right of the box (drawn in code, no image file needed). */
    private static class IconButton extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean over;

        IconButton() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setPreferredSize(new Dimension(40, 34));
            setToolTipText("Choose a date from the calendar");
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
            g2.translate((getWidth() - 22) / 2.0, (getHeight() - 22) / 2.0);
            Color c = over ? SertifiKapGUI.NAVY : SertifiKapGUI.MUTED;
            g2.setColor(c);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new RoundRectangle2D.Double(2, 4, 18, 16, 4, 4));      // the calendar page
            g2.fill(new RoundRectangle2D.Double(2, 4, 18, 5, 4, 4));       // header strip
            g2.drawLine(7, 1, 7, 6);                                       // the two rings
            g2.drawLine(15, 1, 15, 6);
            for (int row = 0; row < 2; row++) {                            // day dots
                for (int col = 0; col < 3; col++) {
                    g2.fillOval(5 + col * 5, 12 + row * 4, 2, 2);
                }
            }
            g2.dispose();
        }
    }
}
