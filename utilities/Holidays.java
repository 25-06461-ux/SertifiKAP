package utilities;

import java.time.DayOfWeek;
import java.time.LocalDate;

// Philippine holidays. No pick-up schedule can be chosen on these days.
public class Holidays {
    // Holidays that fall on the same date every year: {month, day}.
    private static final int[][] FIXED = {
            {1, 1},    // New Year's Day
            {4, 9},    // Araw ng Kagitingan
            {5, 1},    // Labor Day
            {6, 12},   // Independence Day
            {8, 21},   // Ninoy Aquino Day
            {11, 1},   // All Saints' Day
            {11, 2},   // All Souls' Day
            {11, 30},  // Bonifacio Day
            {12, 8},   // Feast of the Immaculate Conception
            {12, 24},  // Christmas Eve
            {12, 25},  // Christmas Day
            {12, 30},  // Rizal Day
            {12, 31}   // New Year's Eve
    };

    /**
     * Holidays whose dates change every year and are announced by proclamation
     * (Chinese New Year, Eid'l Fitr, Eid'l Adha, and any special holiday or local holiday).
     * Add new dates here in the format "yyyy-MM-dd".
     */
    private static final String[] EXTRA_HOLIDAYS = {
            "2027-02-06"  // Chinese New Year 2027
    };

    // True if the date is a holiday.
    public static boolean isHoliday(LocalDate date) {
        for (int[] md : FIXED) {
            if (date.getMonthValue() == md[0] && date.getDayOfMonth() == md[1]) return true;
        }
        // National Heroes Day: the last Monday of August.
        if (date.getMonthValue() == 8 && date.getDayOfWeek() == DayOfWeek.MONDAY
                && date.plusDays(7).getMonthValue() != 8) return true;
        // Maundy Thursday, Good Friday and Black Saturday (counted from Easter Sunday).
        LocalDate easter = easterSunday(date.getYear());
        if (date.equals(easter.minusDays(3)) || date.equals(easter.minusDays(2))
                || date.equals(easter.minusDays(1))) return true;
        // Holidays added by hand above.
        for (String extra : EXTRA_HOLIDAYS) {
            if (date.equals(LocalDate.parse(extra))) return true;
        }
        return false;
    }

    // Easter Sunday of a year (standard Gregorian calendar formula).
    private static LocalDate easterSunday(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(year, month, day);
    }
}
