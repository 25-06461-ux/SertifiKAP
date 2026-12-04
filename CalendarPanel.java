package gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * NEW: a month calendar the resident clicks to choose a date (plain Swing, no external library).
 *  - The arrows move to the previous / next month.
 *  - Days that cannot be chosen (past dates, holidays, too far ahead) are greyed out and ignore clicks.
 *  - Today has a yellow ring, the chosen day is a navy circle.
 * What can be chosen is decided by the three rules given to the constructor, so the same
 * component can be reused and tested with fixed dates.
 */
public class CalendarPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TITLE_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final String[] WEEKDAYS = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
    private static final Color DISABLED_TEXT = new Color(0xB4C0D4);

    private final Supplier<LocalDate> earliest;   // first date that can be chosen
    private final Supplier<LocalDate> latest;     // last date that can be chosen
    private final Predicate<LocalDate> allowed;   // extra rule, e.g. "not a holiday"
    private final Consumer<LocalDate> onPick;     // called when the resident clicks a valid day

    private YearMonth shown;
    private LocalDate selected;

    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
    private final NavButton prev = new NavButton(true);
    private final NavButton next = new NavButton(false);
    private final Map<LocalDate, DayButton> dayButtons = new HashMap<>();

    public CalendarPanel(Supplier<LocalDate> earliest, Supplier<LocalDate> latest,
                         Predicate<LocalDate> allowed, LocalDate selected, Consumer<LocalDate> onPick) {
        super(new BorderLayout(0, 6));
        this.earliest = earliest;
        this.latest = latest;
        this.allowed = allowed;
        this.selected = selected;
        this.onPick = onPick;

        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SertifiKapGUI.LINE, 1),
                BorderFactory.createEmptyBorder(10, 10, 8, 10)));

        // Header: [<]   December 2026   [>]
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        title.setForeground(SertifiKapGUI.NAVY);
        prev.addActionListener(e -> showMonth(shown.minusMonths(1)));
        next.addActionListener(e -> showMonth(shown.plusMonths(1)));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(prev, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Weekday names above the day grid.
        JPanel names = new JPanel(new GridLayout(1, 7, 2, 2));
        names.setOpaque(false);
        for (String d : WEEKDAYS) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
            l.setForeground(SertifiKapGUI.MUTED);
            names.add(l);
        }
        grid.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, 4));
        body.setOpaque(false);
        body.add(names, BorderLayout.NORTH);
        body.add(grid, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JLabel hint = new JLabel("Greyed-out days are not available (past dates, holidays).", SwingConstants.CENTER);
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
        hint.setForeground(SertifiKapGUI.MUTED);
        add(hint, BorderLayout.SOUTH);

        showMonth(selected != null ? YearMonth.from(selected) : YearMonth.from(earliest.get()));
    }

    /* ---------- what the screen / tests can ask ---------- */

    public YearMonth getShownMonth() { return shown; }

    public LocalDate getSelectedDate() { return selected; }

    // True if this date can be chosen right now.
    public boolean isSelectable(LocalDate d) {
        return d != null && !d.isBefore(earliest.get()) && !d.isAfter(latest.get()) && allowed.test(d);
    }

    // The button of a day in the month that is shown (null when that day is in another month).
    public JButton getDayButton(LocalDate d) { return dayButtons.get(d); }

    public JButton getPreviousButton() { return prev; }

    public JButton getNextButton() { return next; }

    // Shows another month (the arrows are switched off outside the allowed range).
    public void showMonth(YearMonth month) {
        shown = month;
        title.setText(month.format(TITLE_FMT));
        grid.removeAll();
        dayButtons.clear();

        // Sunday-first calendar: Sunday = 0 ... Saturday = 6.
        int offset = month.atDay(1).getDayOfWeek().getValue() % 7;
        for (int i = 0; i < offset; i++) grid.add(new JLabel());
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            DayButton b = new DayButton(month.atDay(day));
            dayButtons.put(b.date, b);
            grid.add(b);
        }
        // Always 6 rows so the popup does not jump in size from month to month.
        for (int cells = offset + month.lengthOfMonth(); cells < 42; cells++) grid.add(new JLabel());

        prev.setEnabled(month.isAfter(YearMonth.from(earliest.get())));
        next.setEnabled(month.isBefore(YearMonth.from(latest.get())));
        grid.revalidate();
        grid.repaint();
        repaint();
    }

    /** One day of the month. */
    private class DayButton extends JButton {
        private static final long serialVersionUID = 1L;
        final LocalDate date;
        private boolean over;

        DayButton(LocalDate date) {
            super(String.valueOf(date.getDayOfMonth()));
            this.date = date;
            boolean ok = isSelectable(date);
            setEnabled(ok);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(getFont().deriveFont(Font.PLAIN, 13f));
            setPreferredSize(new Dimension(36, 32));
            setMargin(new java.awt.Insets(0, 0, 0, 0));
            setCursor(ok ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            if (!ok) {
                setToolTipText(date.isAfter(latest.get()) ? "Too far ahead"
                        : date.isBefore(earliest.get()) ? "This date has passed or is too soon"
                        : "Holiday - not available");
            }
            addActionListener(e -> {
                if (!isSelectable(date)) return;   // double check: never accept an invalid day
                selected = date;
                repaintDays();
                if (onPick != null) onPick.accept(date);
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { over = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 2;
            double x = (getWidth() - size) / 2.0, y = (getHeight() - size) / 2.0;
            boolean isSelected = date.equals(selected);
            boolean ok = isEnabled();

            if (isSelected) {
                g2.setColor(SertifiKapGUI.NAVY);
                g2.fill(new Ellipse2D.Double(x, y, size, size));
            } else if (over && ok) {
                g2.setColor(SertifiKapGUI.SOFT);
                g2.fill(new Ellipse2D.Double(x, y, size, size));
            }
            if (date.equals(LocalDate.now())) {   // today: yellow ring
                g2.setColor(SertifiKapGUI.GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(x + 1, y + 1, size - 2, size - 2));
            }
            g2.setColor(isSelected ? Color.WHITE : ok ? SertifiKapGUI.NAVY : DISABLED_TEXT);
            g2.setFont(isSelected ? getFont().deriveFont(Font.BOLD) : getFont());
            java.awt.FontMetrics fm = g2.getFontMetrics();
            String t = getText();
            g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2f,
                    (getHeight() - fm.getHeight()) / 2f + fm.getAscent());
            g2.dispose();
        }
    }

    // Repaints every day so the previously chosen day loses its circle.
    private void repaintDays() {
        for (DayButton b : dayButtons.values()) b.repaint();
    }

    /** The "<" and ">" month arrows. */
    private static class NavButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final boolean left;
        private boolean over;

        NavButton(boolean left) {
            this.left = left;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setPreferredSize(new Dimension(34, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(left ? "Previous month" : "Next month");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { over = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (over && isEnabled()) {
                g2.setColor(SertifiKapGUI.SOFT);
                g2.fillOval(2, 0, getWidth() - 4, getHeight());
            }
            g2.setColor(isEnabled() ? SertifiKapGUI.NAVY : DISABLED_TEXT);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double cx = getWidth() / 2.0, cy = getHeight() / 2.0;
            Path2D arrow = new Path2D.Double();
            if (left) {   // "<": the tip points to the left
                arrow.moveTo(cx + 3, cy - 6);
                arrow.lineTo(cx - 3, cy);
                arrow.lineTo(cx + 3, cy + 6);
            } else {      // ">": the tip points to the right
                arrow.moveTo(cx - 3, cy - 6);
                arrow.lineTo(cx + 3, cy);
                arrow.lineTo(cx - 3, cy + 6);
            }
            g2.draw(arrow);
            g2.dispose();
        }
    }
}
