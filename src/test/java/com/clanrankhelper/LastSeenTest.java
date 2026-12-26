package com.clanrankhelper;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class LastSeenTest
{
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);

    @Test
    public void parsesGameDates()
    {
        assertEquals(LocalDate.of(2026, 12, 6), LastSeen.parse("6-Dec-2026"));
        assertEquals(LocalDate.of(2026, 9, 16), LastSeen.parse(" 16-Sep-2026 "));
    }

    @Test
    public void unknownDatesAreNull()
    {
        assertNull(LastSeen.parse(null));
        assertNull(LastSeen.parse(""));
        assertNull(LastSeen.parse("Not available"));
    }

    @Test
    public void inactiveOnlyAfterTheLimit()
    {
        assertFalse(LastSeen.isInactive(TODAY, TODAY, 30));
        assertFalse(LastSeen.isInactive(TODAY.minusDays(30), TODAY, 30));
        assertTrue(LastSeen.isInactive(TODAY.minusDays(31), TODAY, 30));
    }

    @Test
    public void offOrUnknownIsNeverInactive()
    {
        assertFalse(LastSeen.isInactive(TODAY.minusYears(1), TODAY, 0));
        assertFalse(LastSeen.isInactive(null, TODAY, 30));
    }
}
