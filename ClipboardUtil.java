package utilities;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

// Copies text (like the reference number) to the computer's clipboard.
// Used by both the console version and the GUI.
public class ClipboardUtil {
    // Returns true if the text was copied, false if the clipboard is not available
    // (for example when the program runs on a server with no screen).
    public static boolean copy(String text) {
        if (GraphicsEnvironment.isHeadless()) return false;
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(text), null);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
