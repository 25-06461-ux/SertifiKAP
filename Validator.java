package utilities;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import models.DocumentType;

// Checks that what the resident typed is valid before it is saved.
public class Validator {
    // Strict date format so impossible dates like 2001-02-31 are rejected.
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    // How pick-up dates are shown, e.g. "Mon, Dec 1, 2026".
    public static final DateTimeFormatter PICKUP_FMT =
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH);

    // Pick-up is open every day, 7:00 AM to 8:00 PM, in one-hour time slots.
    public static final String[] PICKUP_SLOTS = {
            "7:00 AM - 8:00 AM", "8:00 AM - 9:00 AM", "9:00 AM - 10:00 AM",
            "10:00 AM - 11:00 AM", "11:00 AM - 12:00 PM", "12:00 PM - 1:00 PM",
            "1:00 PM - 2:00 PM", "2:00 PM - 3:00 PM", "3:00 PM - 4:00 PM",
            "4:00 PM - 5:00 PM", "5:00 PM - 6:00 PM", "6:00 PM - 7:00 PM",
            "7:00 PM - 8:00 PM"
    };

    // The next 10 available days (Monday to Sunday), starting tomorrow.
    // Holidays are skipped automatically, so they never appear in the list.
    public static List<LocalDate> availablePickUpDates() {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate d = LocalDate.now().plusDays(1);
        while (dates.size() < 10) {
            if (!Holidays.isHoliday(d)) dates.add(d);
            d = d.plusDays(1);
        }
        return dates;
    }

    // Letters, spaces, periods, hyphens and apostrophes only (2 to 100 characters).
    public static boolean isValidName(String s) {
        return s.matches("[\\p{L}][\\p{L} .'\\-]{1,99}");
    }

    // Returns the date, or null if it is badly formatted, in the future, or over 120 years ago.
    public static LocalDate parseBirthdate(String s) {
        try {
            LocalDate d = LocalDate.parse(s, DATE_FMT);
            if (d.isAfter(LocalDate.now())) return null;
            if (Period.between(d, LocalDate.now()).getYears() > 120) return null;
            return d;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Age in full years as of today (the system fills this in automatically).
    public static int computeAge(LocalDate birthdate) {
        return Period.between(birthdate, LocalDate.now()).getYears();
    }

    // Philippine mobile number: 11 digits starting with 09.
    public static boolean isValidContact(String s) {
        return s.matches("09\\d{9}");
    }

    // Capitalizes the first letter of every word (for names): "juan dela cruz" -> "Juan Dela Cruz".
    public static String capitalizeWords(String s) {
        StringBuilder sb = new StringBuilder();
        boolean up = true;
        for (char c : s.toCharArray()) {
            sb.append(up ? Character.toUpperCase(c) : c);
            up = (c == ' ' || c == '-');
        }
        return sb.toString();
    }

    // Capitalizes only the first letter (for sentences like the purpose).
    public static String sentenceCase(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // NEW: longest rejection reason accepted.
    public static final int MAX_REASON_LENGTH = 300;

    // NEW: checks the reason an admin types when rejecting a request. Returns null when it is
    // fine, otherwise the message to show. Spaces, tabs, non-breaking and zero-width spaces
    // do not count as text, so a reason made of only those is refused.
    public static String checkRejectionReason(String reason) {
        if (reason == null || reason.replaceAll("[\\s\\u00A0\\u200B]", "").isEmpty()) {
            return "A rejection reason is required. It cannot be empty or contain only spaces.";
        }
        if (reason.trim().length() > MAX_REASON_LENGTH) {
            return "The rejection reason is too long (maximum " + MAX_REASON_LENGTH + " characters).";
        }
        return null;
    }

    /* ---------- NEW: purpose of request (dropdown) ---------- */

    // The choices in the "Purpose of Request" dropdown. "Other" lets the resident type their own.
    public static final String[] PURPOSES = {
            "Work / Employment", "Scholarship", "School Requirement", "Personal Use", "Other"
    };
    public static final String OTHER_PURPOSE = "Other";
    public static final int MAX_PURPOSE_LENGTH = 100;

    // Checks the dropdown choice (and the typed text when "Other" is chosen).
    // Returns null when it is fine, otherwise the message to show.
    public static String checkPurpose(String selected, String otherText) {
        boolean known = false;
        if (selected != null) {
            for (String p : PURPOSES) if (p.equals(selected)) known = true;
        }
        if (!known) return "Please choose a purpose of request from the list.";
        if (OTHER_PURPOSE.equals(selected)) {
            String t = otherText == null ? "" : otherText.trim();
            if (t.length() < 3 || !t.matches(".*[\\p{L}\\p{N}].*")) {
                return "You chose Other. Please type your purpose (at least 3 characters).";
            }
            if (t.length() > MAX_PURPOSE_LENGTH) {
                return "Your purpose is too long (maximum " + MAX_PURPOSE_LENGTH + " characters).";
            }
        }
        return null;
    }

    // The text that is saved and shown everywhere: the chosen option, or "Other: <what they typed>".
    // Call checkPurpose() first.
    public static String buildPurpose(String selected, String otherText) {
        if (OTHER_PURPOSE.equals(selected)) return OTHER_PURPOSE + ": " + sentenceCase(otherText.trim());
        return selected;
    }

    /* ---------- NEW: documents in one transaction ---------- */

    // A transaction needs at least one document, and the same document cannot be listed twice.
    // Returns null when it is fine, otherwise the message to show.
    public static String checkDocumentSelection(List<DocumentType> types) {
        if (types == null || types.isEmpty()) return "Please select at least one document.";
        for (DocumentType t : types) {
            if (t == null) return "One of the selected documents is not valid.";
        }
        if (new HashSet<>(types).size() != types.size()) {
            return "The same document was selected more than once. Select each document only once.";
        }
        return null;
    }

    /* ---------- NEW: pick-up date rules (used by the calendar) ---------- */

    // How far ahead a pick-up date can be chosen.
    public static final int PICKUP_MAX_DAYS_AHEAD = 30;

    // Earliest pick-up date: tomorrow (today and the past can never be chosen).
    public static LocalDate earliestPickUpDate() { return LocalDate.now().plusDays(1); }

    public static LocalDate latestPickUpDate() { return LocalDate.now().plusDays(PICKUP_MAX_DAYS_AHEAD); }

    // True if the date can be chosen: not in the past, not too far ahead and not a holiday.
    public static boolean isValidPickUpDate(LocalDate d) {
        return d != null && !d.isBefore(earliestPickUpDate()) && !d.isAfter(latestPickUpDate())
                && !Holidays.isHoliday(d);
    }
}
