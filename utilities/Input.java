package utilities;

import java.io.Console;
import java.util.Scanner;

// Small helpers for reading what the user types in the console.
public class Input {
    private static final Scanner SC = new Scanner(System.in);

    // Shows a prompt and returns the typed line (trimmed).
    public static String line(String prompt) {
        System.out.print(prompt);
        return SC.hasNextLine() ? SC.nextLine().trim() : "";
    }

    // Reads a password without showing it (only works in a real terminal).
    public static String password(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword(prompt);
            return chars == null ? "" : new String(chars);
        }
        return line(prompt); // fallback for IDEs (password will be visible)
    }

    // Reads a menu number. Returns -1 when the input is not a number.
    public static int choice(String prompt) {
        String s = line(prompt);
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // Keeps asking until the user answers Y or N.
    public static boolean yesNo(String prompt) {
        while (true) {
            String s = line(prompt + " (Y/N): ").toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.println("  Please enter Y or N.");
        }
    }

    // Waits for ENTER so the user can read the screen before returning to the menu.
    public static void pause() {
        line("\n[Back to Main Menu] Press ENTER to continue...");
    }
}
