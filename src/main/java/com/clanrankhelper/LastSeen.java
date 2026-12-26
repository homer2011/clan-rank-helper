package com.clanrankhelper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Helpers for the dates in the "Last seen" column of the clan member list.
 */
final class LastSeen
{
    // The game shows dates like "6-Dec-2026"
    private static final DateTimeFormatter FORMAT = new DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d-MMM-uuuu")
        .toFormatter(Locale.ENGLISH);

    private LastSeen()
    {
    }

    /**
     * @return the date, or null if the text is not a date. The game shows "Not available"
     * for members who have turned off last seen tracking.
     */
    static LocalDate parse(String text)
    {
        if (text == null)
        {
            return null;
        }

        try
        {
            return LocalDate.parse(text.trim(), FORMAT);
        }
        catch (DateTimeParseException e)
        {
            return null;
        }
    }

    /**
     * @param maxInactiveDays 0 or less turns the filter off
     * @return true if the member was last seen more than maxInactiveDays ago.
     * Members without a known date are never considered inactive.
     */
    static boolean isInactive(LocalDate lastSeen, LocalDate today, int maxInactiveDays)
    {
        return maxInactiveDays > 0
            && lastSeen != null
            && lastSeen.isBefore(today.minusDays(maxInactiveDays));
    }
}
