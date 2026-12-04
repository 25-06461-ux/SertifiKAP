package utilities;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

// Capitalizes letters live while typing in a text box.
// eachWord = true  -> every word starts with a capital (names)
// eachWord = false -> only the very first letter is capital (purpose)
public class AutoCapFilter extends DocumentFilter {
    private final boolean eachWord;

    public AutoCapFilter(boolean eachWord) { this.eachWord = eachWord; }

    @Override
    public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
            throws BadLocationException {
        super.insertString(fb, offset, fix(fb, offset, text), attr);
    }

    @Override
    public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
            throws BadLocationException {
        super.replace(fb, offset, length, text == null ? null : fix(fb, offset, text), attrs);
    }

    // Looks at the letter before the typed text and upper-cases the letters that start a word.
    private String fix(FilterBypass fb, int offset, String text) throws BadLocationException {
        StringBuilder sb = new StringBuilder(text);
        char prev = offset == 0 ? ' ' : fb.getDocument().getText(offset - 1, 1).charAt(0);
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            boolean startsWord = eachWord ? (prev == ' ' || prev == '-') : (offset == 0 && i == 0);
            if (startsWord) sb.setCharAt(i, Character.toUpperCase(c));
            prev = c;
        }
        return sb.toString();
    }
}
