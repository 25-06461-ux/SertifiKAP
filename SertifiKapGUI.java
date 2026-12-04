package gui;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import database.ActionResult;
import database.Repository;
import models.DocumentType;
import models.Request;
import models.Staff;
import utilities.AutoCapFilter;
import utilities.ClipboardUtil;
import utilities.Validator;

/* ===================================================================
 *  GRAPHICAL USER INTERFACE (SWING)
 *  Blue and yellow theme based on the SertifiKap logo.
 *  Started from SertifiKap.main() by calling SertifiKapGUI.launch().
 * =================================================================== */
public class SertifiKapGUI extends JFrame {

    /* ================= Theme colors (taken from the logo) ================= */
    static final Color NAVY = new Color(0x0B2A5B);       // main dark blue: headers, main buttons, text
    static final Color BLUE = new Color(0x1B6FD1);       // bright blue: the "Kap" part, focus borders
    static final Color GOLD = new Color(0xF5B800);       // yellow: highlights and the main action button
    static final Color GOLD_SOFT = new Color(0xFFF6D6);  // very light yellow: "next in line" row, reference box
    static final Color GREEN = new Color(0x1E8E5A);      // green: Approve button and "Ready to Pick Up" badge
    static final Color MUTED = new Color(0x3F5578);      // softer blue-gray for small text
    static final Color SOFT = new Color(0xDCE6F5);       // light blue for secondary buttons
    static final Color LINE = new Color(0xC3D1E8);       // thin borders around fields and cards
    static final Color DANGER = new Color(0xB3382C);     // red for Reject and error badges
    static final Color READONLY_BG = new Color(0xEAF0FA); // background of the automatic (read-only) Age field

    // The shared data storage (same file as the console version).
    private final Repository repo = new Repository("sertifikap_data.dat");
    // CardLayout shows one screen (card) at a time inside "root".
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private Staff currentStaff;     // the staff who is logged in (null when nobody)
    private int loginAttempts = 0;  // counts wrong passwords (max 3)

    // request form
    private JCheckBox[] reqDocChecks;                 // NEW: one checkbox per document type
    private JTextField reqName, reqBirth, reqAge, reqYears, reqContact;
    private JComboBox<String> reqPurposeBox;           // NEW: purpose dropdown
    private JTextField reqPurposeOther;                // NEW: only shown when "Other" is chosen
    private JLabel reqPurposeOtherLabel;
    private JPanel reqForm;
    private DatePickerField reqPickDate;               // NEW: calendar date picker
    private JComboBox<String> reqPickTime;
    private JButton reqSubmitBtn;
    private boolean submitting = false;                // NEW: blocks accidental double submissions
    // status
    private JTextField statName, statRef;
    private JTextArea statResult;
    private Badge statBadge;
    // login
    private JTextField loginUser;
    private JPasswordField loginPass;
    private PasswordToggleField loginPassField; // NEW: password box with the show/hide eye
    // dashboard
    private DefaultTableModel tableModel;
    private JTextArea nextDetails;
    private JLabel welcomeLabel;
    private JButton markReviewBtn, approveBtn, rejectBtn;

    // Opens the window on the Swing thread. Called by SertifiKap.main().
    public static void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new SertifiKapGUI().setVisible(true));
    }

    // Builds the window and registers every screen.
    SertifiKapGUI() {
        super("SertifiKap - Barangay Document System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 760);
        setMinimumSize(new Dimension(780, 640));
        setLocationRelativeTo(null);
        // Use the logo as the window icon.
        setIconImage(Logo.toImage(64));

        root.add(buildHome(), "home");
        root.add(buildRequest(), "request");
        root.add(buildStatus(), "status");
        root.add(buildLogin(), "login");
        root.add(buildDashboard(), "dashboard");
        setContentPane(root);
        show("home");
    }

    // Switches to another screen by its name.
    private void show(String name) { cards.show(root, name); }

    /* ================= Color helpers ================= */

    // Blends color a toward color b (t = 0 keeps a, t = 1 gives b).
    static Color mix(Color a, Color b, double t) {
        int r = (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, g, bl, a.getAlpha());
    }

    // Brightness from 0 (black) to 1 (white); decides if a hover should lighten or darken.
    static double luminance(Color c) {
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
    }

    /* ================= Custom components ================= */

    /** Page background: a soft blue-to-yellow gradient with a few faint circles. */
    static class GradientPanel extends JPanel {
        GradientPanel(LayoutManager layout) { super(layout); }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Diagonal gradient: light blue -> almost white -> light yellow
            g2.setPaint(new LinearGradientPaint(0, 0, w, h,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(0xDCE8FA), new Color(0xF4F8FD), new Color(0xFFEFC0)}));
            g2.fillRect(0, 0, w, h);

            // Decorative circles (very transparent so they stay in the background)
            g2.setColor(new Color(27, 111, 209, 26));
            g2.fill(new Ellipse2D.Double(-110, -110, 340, 340));
            g2.setColor(new Color(27, 111, 209, 18));
            g2.fill(new Ellipse2D.Double(w - 150, 50, 150, 150));
            g2.setColor(new Color(245, 184, 0, 45));
            g2.fill(new Ellipse2D.Double(w - 260, h - 230, 420, 420));
            g2.setColor(new Color(245, 184, 0, 35));
            g2.fill(new Ellipse2D.Double(40, h - 90, 120, 120));
            g2.dispose();
        }
    }

    /** White rounded card with a soft shadow, used for forms and info boxes. */
    static class RoundedPanel extends JPanel {
        private final int arc = 26;

        // pad = space between the card edge and its content
        RoundedPanel(LayoutManager layout, int pad) {
            super(layout);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(pad + 4, pad + 6, pad + 10, pad + 6));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = 6, y = 4, w = getWidth() - 12, h = getHeight() - 14;
            // Shadow: a few stacked transparent rounded rectangles
            for (int i = 0; i < 5; i++) {
                g2.setColor(new Color(11, 42, 91, 9));
                g2.fillRoundRect(x - i, y + 3 - i, w + 2 * i, h + 2 * i, arc + 2 * i, arc + 2 * i);
            }
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x, y, w, h, arc, arc);
            g2.setColor(LINE);
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g2.dispose();
        }
    }

    /** Rounded button that changes color when the mouse hovers over it or presses it. */
    static class RoundedButton extends JButton {
        private final Color base;
        private boolean over, down;

        RoundedButton(String text, Color bg, Color fg) {
            super(text);
            this.base = bg;
            setForeground(fg);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(getFont().deriveFont(Font.BOLD, 14f));
            setBorder(BorderFactory.createEmptyBorder(11, 22, 11, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            // Track the mouse so the button can repaint itself with the hover/press color.
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { over = false; down = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { down = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { down = false; repaint(); }
            });
        }

        // Picks the background color for the current state (normal, hover, pressed, disabled).
        private Color fill() {
            if (base.getAlpha() == 0) { // "ghost" button: only shows a soft shape on hover
                if (!over && !down) return null;
                boolean lightText = luminance(getForeground()) > 0.6;
                if (lightText) return new Color(255, 255, 255, down ? 70 : 45);
                return new Color(255, 255, 255, down ? 230 : 170);
            }
            if (!isEnabled()) return mix(base, Color.WHITE, 0.65); // faded when it cannot be used
            if (down) return mix(base, Color.BLACK, 0.18);
            if (over) return luminance(base) < 0.55 ? mix(base, Color.WHITE, 0.14) : mix(base, Color.BLACK, 0.07);
            return base;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Color c = fill();
            if (c != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
            super.paintComponent(g); // draws the button text on top
        }
    }

    /** Small rounded label used to show the request status in color. */
    static class Badge extends JLabel {
        private Color fill = SOFT;

        Badge() {
            setOpaque(false);
            setFont(getFont().deriveFont(Font.BOLD, 13f));
            setBorder(BorderFactory.createEmptyBorder(5, 16, 5, 16));
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        // Changes the text and colors of the badge.
        void set(String text, Color fill, Color textColor) {
            setText(text);
            this.fill = fill;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** The SertifiKap logo: navy shield, document, and a yellow check seal. */
    static class Logo extends JComponent {
        private final int size;

        Logo(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            drawLogo(g2, size);
            g2.dispose();
        }

        // Draws the logo on any Graphics (also used for the window icon).
        // The coordinates follow a 120 x 120 grid and are scaled to the wanted size.
        static void drawLogo(Graphics2D g2, int size) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            double s = size / 120.0;
            g2.scale(s, s);

            // 1) Shield
            Path2D shield = new Path2D.Double();
            shield.moveTo(60, 6);
            shield.lineTo(108, 24);
            shield.lineTo(108, 58);
            shield.curveTo(108, 86, 88, 106, 60, 116);
            shield.curveTo(32, 106, 12, 86, 12, 58);
            shield.lineTo(12, 24);
            shield.closePath();
            g2.setColor(NAVY);
            g2.fill(shield);

            // 2) Document with a cut top-right corner
            Area doc = new Area(new RoundRectangle2D.Double(34, 30, 48, 58, 8, 8));
            Path2D corner = new Path2D.Double();
            corner.moveTo(67, 30);
            corner.lineTo(82, 30);
            corner.lineTo(82, 45);
            corner.closePath();
            doc.subtract(new Area(corner));
            g2.setColor(Color.WHITE);
            g2.fill(doc);

            // 3) The folded corner and two text lines on the document
            Path2D fold = new Path2D.Double();
            fold.moveTo(67, 30);
            fold.lineTo(67, 45);
            fold.lineTo(82, 45);
            fold.closePath();
            g2.setColor(new Color(0xCFE0F7));
            g2.fill(fold);
            g2.setColor(new Color(0x9DB5D9));
            g2.fill(new RoundRectangle2D.Double(42, 56, 26, 4, 4, 4));
            g2.fill(new RoundRectangle2D.Double(42, 66, 20, 4, 4, 4));

            // 4) Yellow seal with a white ring and a navy check mark
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(82 - 21, 82 - 21, 42, 42));
            g2.setColor(GOLD);
            g2.fill(new Ellipse2D.Double(82 - 17, 82 - 17, 34, 34));
            g2.setColor(NAVY);
            g2.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D check = new Path2D.Double();
            check.moveTo(73, 82);
            check.lineTo(80, 89);
            check.lineTo(92, 75);
            g2.draw(check);
        }

        // Turns the logo into an image (for the window icon).
        static BufferedImage toImage(int size) {
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            drawLogo(g2, size);
            g2.dispose();
            return img;
        }
    }

    /* ================= Reusable pieces ================= */

    // The "SertifiKap" name with "Sertifi" in navy and "Kap" in blue, centered.
    static JLabel wordmark(float size) {
        JLabel l = new JLabel("<html><span style='color:#0B2A5B'>Sertifi</span>"
                + "<span style='color:#1B6FD1'>Kap</span></html>");
        l.setFont(l.getFont().deriveFont(Font.BOLD, size));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }

    // Creates a text label with a given size, weight and color.
    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        l.setForeground(color);
        return l;
    }

    // Creates a rounded button with hover effect.
    static RoundedButton button(String text, Color bg, Color fg) {
        return new RoundedButton(text, bg, fg);
    }

    // Gives a text field a thin border that turns blue and thicker when the user clicks into it.
    private void styleField(JComponent field) {
        Border normal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(5, 9, 5, 9));
        Border focused = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BLUE, 2),
                BorderFactory.createEmptyBorder(4, 8, 4, 8));
        field.setBorder(normal);
        field.setBackground(Color.WHITE);
        field.setFont(field.getFont().deriveFont(14f));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { field.setBorder(focused); }
            @Override public void focusLost(FocusEvent e) { field.setBorder(normal); }
        });
    }

    /** Navy top bar with a back button, a centered title, and a thin yellow line under it. */
    private JPanel header(String title, String buttonText, Runnable action) {
        return header(title, buttonText, action, null);
    }

    // Same header, with an optional component on the right side (used for "Signed in as ...").
    private JPanel header(String title, String buttonText, Runnable action, JComponent east) {
        JPanel h = new JPanel(new BorderLayout(16, 0));
        h.setBackground(NAVY);
        h.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, GOLD),
                BorderFactory.createEmptyBorder(10, 14, 10, 20)));
        RoundedButton back = button(buttonText, new Color(0, 0, 0, 0), Color.WHITE);
        back.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        back.addActionListener(e -> action.run());

        JLabel t = label(title, 18, true, Color.WHITE);
        t.setHorizontalAlignment(SwingConstants.CENTER);

        // An invisible spacer the same width as the back button keeps the title truly centered.
        if (east == null) {
            JPanel spacer = new JPanel();
            spacer.setOpaque(false);
            spacer.setPreferredSize(back.getPreferredSize());
            east = spacer;
        }
        h.add(back, BorderLayout.WEST);
        h.add(t, BorderLayout.CENTER);
        h.add(east, BorderLayout.EAST);
        return h;
    }

    // A transparent panel with a grid layout used to line up labels and fields.
    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return p;
    }

    // Adds one form row: a label on the left and the input field on the right.
    private JLabel row(JPanel p, int y, String text, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.insets = new Insets(6, 0, 6, 18);
        JLabel rowLabel = label(text, 14, false, NAVY);
        p.add(rowLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        if (field instanceof JTextField) styleField(field);
        if (!field.isPreferredSizeSet()) field.setPreferredSize(new Dimension(300, 38));
        p.add(field, c);
        return rowLabel;
    }

    // Puts a card in the middle of the page; adds a scrollbar only if the window is too small.
    private JScrollPane centered(JComponent card) {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        wrap.add(card);
        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE); // avoids background smearing
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    // A white card with a bold title on top and some content below it.
    private RoundedPanel cardWithTitle(String title, JComponent content) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8), 12);
        card.add(label(title, 14, true, NAVY), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    // A read-only text box with a monospaced font (used for results and details).
    private JTextArea textArea(int rows) {
        JTextArea a = new JTextArea(rows, 40);
        a.setEditable(false);
        a.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        a.setForeground(NAVY);
        a.setBackground(Color.WHITE);
        a.setMargin(new Insets(10, 12, 10, 12));
        return a;
    }

    // Pop-up for wrong or missing input.
    // (The pop-up helpers below are package-private so tests can answer them without a screen.)
    void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Please check your entry", JOptionPane.WARNING_MESSAGE);
    }

    // NEW: pop-up for an admin action that did not work (the message says why).
    void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Action not completed", JOptionPane.ERROR_MESSAGE);
    }

    // Pop-up for general information.
    void info(String msg) {
        JOptionPane.showMessageDialog(this, msg, "SertifiKap", JOptionPane.INFORMATION_MESSAGE);
    }

    // Yes / No question. Returns true when the admin clicks Yes.
    boolean confirm(String message, String title, int messageType) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.YES_NO_OPTION, messageType)
                == JOptionPane.YES_OPTION;
    }

    // Asks the admin to type a short text. Returns null when the dialog is cancelled.
    String askText(String message, String title) {
        return JOptionPane.showInputDialog(this, message, title, JOptionPane.PLAIN_MESSAGE);
    }

    // Converts text to a number; returns null if it is not a valid number.
    private Integer toInt(String s) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    // Turns a request into the multi-line text shown in the status page and dashboard.
    private String describe(Request r) {
        return "Reference Number : " + r.getReferenceNumber()
                + "\n" + describeDocuments(r)
                + "\nFull Name        : " + r.getFullName()
                + "\nBirthdate        : " + r.getBirthdate()
                + "\nAge              : " + r.getAge()
                + "\nYears Resident   : " + r.getYearsOfResidency()
                + "\nContact Number   : " + r.getContactNumber()
                + "\nPurpose          : " + r.getPurpose()
                + "\nPick-up Schedule : " + r.getPickUpSchedule();
    }

    // NEW: every document of the transaction, one per line, e.g.
    //   Documents (2)    : Barangay Clearance
    //                      Certificate of Residency
    private String describeDocuments(Request r) {
        List<DocumentType> docs = r.getDocumentTypes();
        StringBuilder sb = new StringBuilder();
        sb.append(docs.size() == 1 ? "Document         : " : String.format("%-17s: ", "Documents (" + docs.size() + ")"));
        for (int i = 0; i < docs.size(); i++) {
            if (i > 0) sb.append("\n                   ");
            sb.append(docs.get(i));
        }
        return sb.toString();
    }

    /* ================= Home ================= */

    // The first screen: everything is centered both across and down the window.
    private JPanel buildHome() {
        GradientPanel page = new GradientPanel(new GridBagLayout()); // a single child is centered

        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        Logo logo = new Logo(130);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel title = wordmark(52f);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel tag = label("BARANGAY DOCUMENT SYSTEM", 13, true, MUTED);
        tag.setAlignmentX(Component.CENTER_ALIGNMENT);

        col.add(logo);
        col.add(Box.createVerticalStrut(14));
        col.add(title);
        col.add(Box.createVerticalStrut(6));
        col.add(tag);
        col.add(Box.createVerticalStrut(40));

        // Yellow = main action, navy = second action, light blue = staff area.
        JButton request = button("Request Document", GOLD, NAVY);
        JButton status = button("Check Request Status", NAVY, Color.WHITE);
        JButton admin = button("Admin Log In", SOFT, NAVY);
        JButton exit = button("Exit", new Color(0, 0, 0, 0), MUTED);
        request.addActionListener(e -> {
            reqPickDate.refreshRange(); // forget a chosen date that is no longer allowed
            show("request");
        });
        status.addActionListener(e -> show("status"));
        admin.addActionListener(e -> {
            loginAttempts = 0;
            loginUser.setText("");
            loginPass.setText("");
            loginPassField.hidePassword(); // always start with the password hidden
            show("login");
        });
        exit.addActionListener(e -> System.exit(0));

        // Same size and centered for all four buttons.
        for (JButton b : new JButton[]{request, status, admin, exit}) {
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.setMaximumSize(new Dimension(330, 48));
            b.setPreferredSize(new Dimension(330, 48));
            col.add(b);
            col.add(Box.createVerticalStrut(12));
        }
        page.add(col);
        return page;
    }

    /* ================= Request Document ================= */

    // The form where a resident chooses one or more documents, enters their details and picks a pick-up schedule.
    private JPanel buildRequest() {
        GradientPanel page = new GradientPanel(new BorderLayout());
        page.add(header("Request Document", "< Home", () -> show("home")), BorderLayout.NORTH);

        // NEW: checkboxes, so one transaction can contain any combination of documents.
        JPanel docPanel = new JPanel();
        docPanel.setOpaque(false);
        docPanel.setLayout(new BoxLayout(docPanel, BoxLayout.Y_AXIS));
        DocumentType[] types = DocumentType.values();
        reqDocChecks = new JCheckBox[types.length];
        for (int i = 0; i < types.length; i++) {
            JCheckBox box = new JCheckBox(types[i].toString());
            box.setOpaque(false);
            box.setFocusPainted(false);
            box.setForeground(NAVY);
            box.setFont(box.getFont().deriveFont(Font.PLAIN, 14f));
            reqDocChecks[i] = box;
            docPanel.add(box);
        }
        docPanel.setPreferredSize(new Dimension(300, 24 * types.length + 8));

        reqName = new JTextField();
        reqBirth = new JTextField();
        reqAge = new JTextField();
        reqYears = new JTextField();
        reqContact = new JTextField();
        // Capitalize automatically while typing: names -> every word.
        ((AbstractDocument) reqName.getDocument()).setDocumentFilter(new AutoCapFilter(true));

        // NEW: purpose dropdown. Nothing is chosen at first; "Other" reveals a text box.
        reqPurposeBox = new JComboBox<>(Validator.PURPOSES);
        reqPurposeBox.setBackground(Color.WHITE);
        reqPurposeBox.setSelectedIndex(-1);
        reqPurposeOther = new JTextField();
        ((AbstractDocument) reqPurposeOther.getDocument()).setDocumentFilter(new AutoCapFilter(false));
        reqPurposeBox.addActionListener(e -> updatePurposeOtherVisibility());

        // NEW: calendar instead of a list of dates.
        reqPickDate = new DatePickerField();
        reqPickTime = new JComboBox<>(Validator.PICKUP_SLOTS);
        reqPickTime.setBackground(Color.WHITE);

        // The age is filled in automatically as soon as a valid birthdate is typed.
        Runnable fillAge = () -> {
            LocalDate b = Validator.parseBirthdate(reqBirth.getText().trim());
            reqAge.setText(b == null ? "" : String.valueOf(Validator.computeAge(b)));
        };
        reqBirth.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { fillAge.run(); }
            @Override public void removeUpdate(DocumentEvent e) { fillAge.run(); }
            @Override public void changedUpdate(DocumentEvent e) { fillAge.run(); }
        });

        JPanel form = formPanel();
        reqForm = form;
        row(form, 0, "Documents (pick one or more)", docPanel);
        row(form, 1, "Full Name", reqName);
        row(form, 2, "Birthdate (YYYY-MM-DD)", reqBirth);
        row(form, 3, "Age (automatic)", reqAge);
        row(form, 4, "Years of Residency", reqYears);
        row(form, 5, "Contact (09XXXXXXXXX)", reqContact);
        row(form, 6, "Purpose of Request", reqPurposeBox);
        reqPurposeOtherLabel = row(form, 7, "Please specify", reqPurposeOther);
        row(form, 8, "Pick-up Date", reqPickDate);
        row(form, 9, "Pick-up Time", reqPickTime);
        updatePurposeOtherVisibility();

        // The age box cannot be typed in: it only shows the computed age.
        reqAge.setEditable(false);
        reqAge.setFocusable(false);
        reqAge.setBackground(READONLY_BG);

        reqSubmitBtn = button("Submit Request", GOLD, NAVY);
        reqSubmitBtn.addActionListener(e -> submitRequest());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        south.setOpaque(false);
        south.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        south.add(reqSubmitBtn);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8), 20);
        card.add(label("Fill in your details", 18, true, NAVY), BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);

        page.add(centered(card), BorderLayout.CENTER);
        return page;
    }

    // Shows the "Please specify" box only while the purpose "Other" is selected.
    private void updatePurposeOtherVisibility() {
        boolean other = Validator.OTHER_PURPOSE.equals(reqPurposeBox.getSelectedItem());
        reqPurposeOtherLabel.setVisible(other);
        reqPurposeOther.setVisible(other);
        if (!other) reqPurposeOther.setText("");
        if (reqForm != null) {
            reqForm.revalidate();
            reqForm.repaint();
        }
    }

    // The documents that are ticked, in the order of the list.
    private List<DocumentType> selectedDocuments() {
        List<DocumentType> chosen = new ArrayList<>();
        DocumentType[] types = DocumentType.values();
        for (int i = 0; i < reqDocChecks.length; i++) {
            if (reqDocChecks[i].isSelected()) chosen.add(types[i]);
        }
        return chosen;
    }

    // Checks every field (same rules as the console version), saves the request,
    // then shows the receipt with the reference number.
    private void submitRequest() {
        if (submitting) return; // a second click while the first one is still being processed

        List<DocumentType> docs = selectedDocuments();
        String docProblem = Validator.checkDocumentSelection(docs);
        if (docProblem != null) {
            warn(docProblem);
            return;
        }
        String name = Validator.capitalizeWords(reqName.getText().trim());
        if (!Validator.isValidName(name)) {
            warn("Invalid name. Use letters, spaces, periods, hyphens or apostrophes only.");
            return;
        }
        LocalDate birth = Validator.parseBirthdate(reqBirth.getText().trim());
        if (birth == null) {
            warn("Invalid birthdate. Use YYYY-MM-DD (e.g., 2001-05-24), not a future date.");
            return;
        }
        int age = Validator.computeAge(birth); // automatic: matches what the Age box shows
        Integer years = toInt(reqYears.getText());
        if (years == null || years < 0 || years > age) {
            warn("Enter a valid number of years (0 up to your age).");
            return;
        }
        String contact = reqContact.getText().replaceAll("[\\s-]", "");
        if (!Validator.isValidContact(contact)) {
            warn("Invalid contact number. It must be 11 digits starting with 09.");
            return;
        }
        String selectedPurpose = (String) reqPurposeBox.getSelectedItem();
        String purposeProblem = Validator.checkPurpose(selectedPurpose, reqPurposeOther.getText());
        if (purposeProblem != null) {
            warn(purposeProblem);
            return;
        }
        String purpose = Validator.buildPurpose(selectedPurpose, reqPurposeOther.getText());
        LocalDate pickDate = reqPickDate.getSelectedDate();
        if (pickDate == null) {
            warn("Please choose your pick-up date from the calendar.");
            return;
        }
        if (!Validator.isValidPickUpDate(pickDate)) {
            warn("That pick-up date is no longer available (past date, holiday or too far ahead). "
                    + "Please choose another date from the calendar.");
            reqPickDate.refreshRange();
            return;
        }
        if (reqPickTime.getSelectedItem() == null) {
            warn("Please choose your pick-up time.");
            return;
        }
        Request duplicate = repo.findActiveDuplicate(name, birth, docs);
        if (duplicate != null) {
            warn("You already have an active request for the same document(s):\n"
                    + duplicate.getReferenceNumber() + " (" + duplicate.getStatus() + ").\n"
                    + "Please use Check Request Status to follow it. No new request was created.");
            return;
        }

        // Everything is valid: save ONE request that holds every selected document.
        submitting = true;
        reqSubmitBtn.setEnabled(false);
        try {
            Request r = repo.createRequest(name, birth, age, "", years, contact, purpose, docs,
                    pickDate, (String) reqPickTime.getSelectedItem());

            // Show the receipt. It waits here until the resident presses Done.
            showReceipt(r);

            // Clear the form for the next resident and go back to the main menu (home screen).
            for (JTextField f : new JTextField[]{reqName, reqBirth, reqAge, reqYears, reqContact}) {
                f.setText("");
            }
            for (JCheckBox box : reqDocChecks) box.setSelected(false);
            reqPurposeBox.setSelectedIndex(-1);
            reqPickDate.setSelectedDate(null);
            reqPickTime.setSelectedIndex(0);
            show("home");
        } catch (RuntimeException ex) {
            warn("The request could not be saved: " + ex.getMessage());
        } finally {
            submitting = false;
            reqSubmitBtn.setEnabled(true);
        }
    }

    /* ================= Receipt ================= */

    /**
     * The card that shows the reference number. It is designed to look good in a screenshot.
     * Only non-sensitive details are shown (no address, birthdate or contact number).
     */
    public static class ReceiptCard extends RoundedPanel {
        public ReceiptCard(Request r, int position, int total) {
            super(null, 18);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

            // Logo + name at the top
            JPanel brand = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
            brand.setOpaque(false);
            brand.add(new Logo(44));
            brand.add(wordmark(28f));
            brand.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(brand);
            add(Box.createVerticalStrut(6));

            JLabel sub = label("REQUEST RECEIPT", 12, true, MUTED);
            sub.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(sub);
            add(Box.createVerticalStrut(18));

            // The reference number in a yellow-outlined box so it stands out
            JPanel refBox = new JPanel();
            refBox.setLayout(new BoxLayout(refBox, BoxLayout.Y_AXIS));
            refBox.setBackground(GOLD_SOFT);
            refBox.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GOLD, 2),
                    BorderFactory.createEmptyBorder(10, 22, 12, 22)));
            JLabel refTitle = label("REFERENCE NUMBER", 12, true, MUTED);
            refTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel refValue = new JLabel(r.getReferenceNumber());
            refValue.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
            refValue.setForeground(NAVY);
            refValue.setAlignmentX(Component.CENTER_ALIGNMENT);
            refBox.add(refTitle);
            refBox.add(Box.createVerticalStrut(4));
            refBox.add(refValue);
            refBox.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(refBox);
            add(Box.createVerticalStrut(18));

            // Basic details of the request
            JPanel details = new JPanel(new GridBagLayout());
            details.setOpaque(false);
            // All documents of this ONE transaction, one per line.
            int docCount = r.getDocumentCount();
            StringBuilder docs = new StringBuilder("<html>");
            for (int i = 0; i < docCount; i++) {
                if (i > 0) docs.append("<br>");
                docs.append(r.getDocumentTypes().get(i));
            }
            docs.append("</html>");
            addDetail(details, 0, docCount == 1 ? "Document" : "Documents (" + docCount + ")", docs.toString());
            addDetail(details, 1, "Name", r.getFullName());
            addDetail(details, 2, "Queue Number", r.getQueueLabel());
            addDetail(details, 3, "Queue Position", position + " of " + total + " pending");
            addDetail(details, 4, "Pick-up Date", r.getPickUpDate().format(Validator.PICKUP_FMT));
            addDetail(details, 5, "Pick-up Time", r.getPickUpSlot());
            addDetail(details, 6, "Date Submitted", LocalDate.now().toString());
            details.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(details);
            add(Box.createVerticalStrut(16));

            // Reminder for the resident
            JLabel note = new JLabel("<html><div style='text-align:center;width:320px'>"
                    + "Screenshot this receipt or copy the reference number. You need your name and "
                    + "reference number to check your status.</div></html>");
            note.setFont(note.getFont().deriveFont(Font.PLAIN, 12f));
            note.setForeground(MUTED);
            note.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(note);
        }

        // Adds one "label : value" line to the details grid.
        private static void addDetail(JPanel p, int y, String key, String value) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = y;
            c.anchor = GridBagConstraints.NORTHWEST; // keeps the label level with the first line of a long value
            c.insets = new Insets(3, 0, 3, 16);
            c.gridx = 0;
            p.add(label(key, 13, false, MUTED), c);
            c.gridx = 1;
            c.insets = new Insets(3, 0, 3, 0);
            p.add(label(value, 13, true, NAVY), c);
        }
    }

    // Shows the receipt window with only two buttons: Copy Reference Number and Done.
    // Done just closes the window; submitRequest() then returns to the main menu (it does NOT exit).
    void showReceipt(Request r) {
        JDialog dialog = new JDialog(this, "Request Submitted", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        ReceiptCard card = new ReceiptCard(r, repo.getQueuePosition(r), repo.getTotalPending());

        // Copies only the reference number to the clipboard, then briefly shows "Copied!".
        JButton copy = button("Copy Reference Number", GOLD, NAVY);
        copy.addActionListener(e -> {
            if (ClipboardUtil.copy(r.getReferenceNumber())) {
                copy.setText("Copied!");
                javax.swing.Timer reset = new javax.swing.Timer(2000, ev -> copy.setText("Copy Reference Number"));
                reset.setRepeats(false);
                reset.start();
            } else {
                warn("The clipboard is not available. Please take a screenshot instead.");
            }
        });

        JButton done = button("Done", NAVY, Color.WHITE);
        done.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(copy);
        buttons.add(done);

        GradientPanel content = new GradientPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(14, 22, 20, 22));
        content.add(card, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true); // waits here until the dialog is closed
    }

    /* ================= Check Status ================= */

    // Screen where a resident types their name and reference number to see the status.
    private JPanel buildStatus() {
        GradientPanel page = new GradientPanel(new BorderLayout());
        page.add(header("Check Request Status", "< Home", () -> show("home")), BorderLayout.NORTH);

        statName = new JTextField();
        statRef = new JTextField();
        JPanel form = formPanel();
        row(form, 0, "Full Name", statName);
        row(form, 1, "Reference Number", statRef);
        statRef.addActionListener(e -> checkStatus()); // pressing ENTER also searches

        JButton search = button("Check Status", GOLD, NAVY);
        search.addActionListener(e -> checkStatus());

        // The colored badge shows the status at a glance (Pending, Under Review, ...).
        statBadge = new Badge();
        statBadge.set("No result yet", SOFT, MUTED);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        actionRow.setOpaque(false);
        actionRow.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));
        actionRow.add(search);
        actionRow.add(statBadge);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel heading = label("Find your request", 18, true, NAVY);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(heading);
        top.add(form);
        top.add(actionRow);

        statResult = textArea(12);
        statResult.setText("Enter your name and reference number, then press Check Status.");
        JScrollPane resultScroll = new JScrollPane(statResult);
        resultScroll.setBorder(BorderFactory.createLineBorder(LINE));

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 6), 20);
        card.add(top, BorderLayout.NORTH);
        card.add(resultScroll, BorderLayout.CENTER);

        page.add(centered(card), BorderLayout.CENTER);
        return page;
    }

    // Looks up the request and shows its details, status badge and what happens next.
    private void checkStatus() {
        Request r = repo.findRequest(statName.getText(), statRef.getText());
        if (r == null) {
            statBadge.set("Not found", DANGER, Color.WHITE);
            statResult.setText("No matching request found.\nPlease check your name and reference number.");
            return;
        }

        // Badge color depends on the status.
        String text = r.getStatus().toString().toUpperCase();
        switch (r.getStatus()) {
            case PENDING: statBadge.set(text, GOLD, NAVY); break;
            case UNDER_REVIEW: statBadge.set(text, BLUE, Color.WHITE); break;
            case READY_TO_PICK_UP: statBadge.set(text, GREEN, Color.WHITE); break;
            case COMPLETED: statBadge.set(text, MUTED, Color.WHITE); break;
            default: statBadge.set(text, DANGER, Color.WHITE); break;
        }

        StringBuilder sb = new StringBuilder(describe(r));
        sb.append("\n\nQueue Number     : ").append(r.getQueueLabel());
        sb.append("\nStatus           : ").append(r.getStatus());
        switch (r.getStatus()) {
            case PENDING:
                sb.append("\nQueue Position   : ").append(repo.getQueuePosition(r))
                  .append(" of ").append(repo.getTotalPending()).append(" pending");
                break;
            case UNDER_REVIEW:
                sb.append("\n\nThe staff is reviewing your information.");
                break;
            case READY_TO_PICK_UP:
                sb.append("\n\nApproved! Your document is READY TO PICK UP.")
                  .append("\nPlease pick it up on: ").append(r.getPickUpSchedule());
                break;
            case REJECTED:
                sb.append("\nRejection Reason : ").append(r.getRejectionReason())
                  .append("\n\nPlease fix the problem above and submit a new request.");
                break;
            case COMPLETED:
                sb.append("\n\nYour document has already been released. Thank you!");
                break;
        }
        statResult.setText(sb.toString());
        statResult.setCaretPosition(0);
    }

    /* ================= Admin Login (authorized personnel only) ================= */

    // Staff log in screen. There is no sign up: only the accounts listed in
    // Repository.AUTHORIZED_STAFF can enter.
    private JPanel buildLogin() {
        GradientPanel page = new GradientPanel(new BorderLayout());
        page.add(header("Admin", "< Home", () -> show("home")), BorderLayout.NORTH);

        loginUser = new JTextField();
        // NEW: the password box has an eye button inside it to show / hide the typed password.
        loginPassField = new PasswordToggleField();
        loginPass = loginPassField.getPasswordField(); // the login code below still reads this field
        loginPass.addActionListener(e -> doLogin()); // pressing ENTER in the password field logs in

        RoundedPanel card = new RoundedPanel(null, 24);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        Logo logo = new Logo(68);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = label("Staff Log In", 22, true, NAVY);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel only = label("Authorized barangay personnel only", 12, false, MUTED);
        only.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);
        card.add(Box.createVerticalStrut(8));
        card.add(t);
        card.add(Box.createVerticalStrut(2));
        card.add(only);

        JPanel form = formPanel();
        row(form, 0, "Username", loginUser);
        row(form, 1, "Password", loginPassField);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(form);
        card.add(Box.createVerticalStrut(6));

        JButton login = button("Log In", NAVY, Color.WHITE);
        login.addActionListener(e -> doLogin());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btns.setOpaque(false);
        btns.add(login);
        btns.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(btns);

        page.add(centered(card), BorderLayout.CENTER);
        return page;
    }

    // Checks the username and password. After 3 wrong tries it returns to the home screen.
    private void doLogin() {
        Staff s = repo.authenticate(loginUser.getText().trim(), new String(loginPass.getPassword()));
        if (s != null) {
            currentStaff = s;
            loginAttempts = 0;
            loginPass.setText("");
            loginPassField.hidePassword();
            welcomeLabel.setText("Signed in as " + s.getUsername());
            refreshDashboard();
            show("dashboard");
            return;
        }
        loginAttempts++;
        loginPass.setText("");
        if (loginAttempts >= 3) {
            warn("Too many failed attempts. Returning to the main menu.");
            loginAttempts = 0;
            show("home");
        } else {
            warn("Incorrect username or password. Attempt " + loginAttempts + " of 3.");
        }
    }

    /* ================= Dashboard ================= */

    // Staff screen: the queue table, the request details, and the three action buttons.
    // Flow: Mark Under Review -> read the information -> Approve or Reject.
    private JPanel buildDashboard() {
        GradientPanel page = new GradientPanel(new BorderLayout());

        welcomeLabel = label("", 13, false, Color.WHITE);
        page.add(header("Request Queue (First Come, First Served)", "Log Out", this::logout, welcomeLabel),
                BorderLayout.NORTH);

        // Table of waiting requests (cells cannot be edited).
        tableModel = new DefaultTableModel(new String[]{"Queue", "Reference", "Document(s)", "Qty", "Name", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.setGridColor(LINE);
        table.setForeground(NAVY);
        table.setSelectionBackground(SOFT);
        table.setSelectionForeground(NAVY);

        // Navy table header with white text.
        DefaultTableCellRenderer headRenderer = new DefaultTableCellRenderer();
        headRenderer.setBackground(NAVY);
        headRenderer.setForeground(Color.WHITE);
        headRenderer.setFont(table.getFont().deriveFont(Font.BOLD, 13f));
        headRenderer.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        table.getTableHeader().setDefaultRenderer(headRenderer);

        // The first row (the request handled first) gets a light yellow background.
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                if (!selected) c.setBackground(row == 0 ? GOLD_SOFT : Color.WHITE);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        });

        // Column widths: the document list needs the most room; "Qty" is the number of documents.
        int[] widths = {60, 170, 270, 45, 150, 120};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(LINE));
        nextDetails = textArea(10);
        JScrollPane detailScroll = new JScrollPane(nextDetails);
        detailScroll.setBorder(BorderFactory.createLineBorder(LINE));

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(10, 16, 0, 16));
        center.add(cardWithTitle("Queue: the top row is handled first", tableScroll));
        center.add(cardWithTitle("Request information", detailScroll));
        page.add(center, BorderLayout.CENTER);

        // Action buttons: Mark Under Review (yellow), Approve (green), Reject (red).
        markReviewBtn = button("Mark Under Review", GOLD, NAVY);
        approveBtn = button("Approve", GREEN, Color.WHITE);
        rejectBtn = button("Reject", DANGER, Color.WHITE);
        markReviewBtn.addActionListener(e -> markUnderReview());
        approveBtn.addActionListener(e -> approve());
        rejectBtn.addActionListener(e -> reject());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 12));
        btns.setOpaque(false);
        btns.add(markReviewBtn);
        btns.add(approveBtn);
        btns.add(rejectBtn);
        page.add(btns, BorderLayout.SOUTH);
        return page;
    }

    // Reloads the table, the details box and the buttons from the saved data.
    private void refreshDashboard() {
        tableModel.setRowCount(0);
        List<Request> active = repo.getActiveQueue();
        for (Request r : active) {
            tableModel.addRow(new Object[]{r.getQueueLabel(), r.getReferenceNumber(),
                    r.getDocumentsLabel(), r.getDocumentCount(), r.getFullName(), r.getStatus()});
        }

        Request review = repo.getCurrentUnderReview();
        List<Request> pending = repo.getPendingQueue();

        if (review != null) {
            // The admin is reading this request: show the full information.
            nextDetails.setText("UNDER REVIEW - read the information, then Approve or Reject.\n\n"
                    + describe(review));
        } else if (!pending.isEmpty()) {
            // Not reviewing yet: only show who is next, the details appear after Mark Under Review.
            Request next = pending.get(0);
            nextDetails.setText("Next in line: " + next.getQueueLabel() + " | " + next.getReferenceNumber()
                    + "\n\nPress 'Mark Under Review' to start reading the information.");
        } else {
            nextDetails.setText("No Pending Requests.");
        }
        nextDetails.setCaretPosition(0);

        // Mark Under Review only works when nobody is being reviewed and someone is waiting.
        // Approve / Reject only work while a request is Under Review.
        markReviewBtn.setEnabled(review == null && !pending.isEmpty());
        approveBtn.setEnabled(review != null);
        rejectBtn.setEnabled(review != null);
    }

    // Logs the staff out and returns to the home screen.
    private void logout() {
        currentStaff = null;
        show("home");
    }

    // Takes the earliest pending request (first come, first served) and marks it Under Review.
    // The checks (authorized admin, first in line, only one at a time) are done by the Repository.
    private void markUnderReview() {
        try {
            List<Request> pending = repo.getPendingQueue();
            if (pending.isEmpty()) { info("No Pending Requests."); return; }
            ActionResult result = repo.startReview(pending.get(0), currentStaff); // earliest = first come, first served
            if (!result.isSuccess()) error(result.getMessage());
        } catch (RuntimeException ex) {
            error("Unexpected error: " + ex.getMessage());
        }
        refreshDashboard();
    }

    // Approve the request being reviewed. Asks for confirmation first; the Repository refuses
    // requests that are already approved / rejected / completed or have missing information.
    private void approve() {
        try {
            Request r = repo.getCurrentUnderReview();
            if (r == null) { info("Mark a request as Under Review first."); return; }

            if (!confirm("Approve request " + r.getReferenceNumber() + " of " + r.getFullName() + "?\n"
                            + "The resident will see READY TO PICK UP.",
                    "Approve Request", JOptionPane.QUESTION_MESSAGE)) return;

            ActionResult result = repo.approveRequest(r, currentStaff);
            refreshDashboard(); // the table and buttons change right away after a successful approval
            if (result.isSuccess()) info(result.getMessage()); else error(result.getMessage());
        } catch (RuntimeException ex) {
            error("Unexpected error: " + ex.getMessage());
            refreshDashboard();
        }
    }

    // Reject the request being reviewed after a confirmation. A reason is required (not empty,
    // not only spaces) because the resident will read it and can submit a corrected request.
    private void reject() {
        try {
            Request r = repo.getCurrentUnderReview();
            if (r == null) { info("Mark a request as Under Review first."); return; }

            if (!confirm("Are you sure you want to reject request " + r.getReferenceNumber()
                            + "\nof " + r.getFullName() + "?",
                    "Reject Request", JOptionPane.WARNING_MESSAGE)) return;

            String reason;
            while (true) {
                reason = askText("Reason for rejection (the resident will see this so they can fix it):",
                        "Reject Request");
                if (reason == null) return; // cancelled
                String problem = Validator.checkRejectionReason(reason);
                if (problem == null) break;
                warn(problem); // empty / spaces only / too long: ask again
            }

            ActionResult result = repo.rejectRequest(r, reason, currentStaff);
            refreshDashboard();
            if (result.isSuccess()) info(result.getMessage()); else error(result.getMessage());
        } catch (RuntimeException ex) {
            error("Unexpected error: " + ex.getMessage());
            refreshDashboard();
        }
    }
}
