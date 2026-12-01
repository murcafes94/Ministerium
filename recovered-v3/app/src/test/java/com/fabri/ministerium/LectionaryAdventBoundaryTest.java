package com.fabri.ministerium;
import java.util.Calendar;
import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.*;
public class LectionaryAdventBoundaryTest {
    @Test public void advent2026BeginsAtCivilDayBoundary() {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("America/Guayaquil"));
        date.clear();
        date.set(2026, Calendar.NOVEMBER, 28, 23, 59);
        assertEquals(2026, LectionaryRuleEngine.liturgicalYear(date));
        date.add(Calendar.MINUTE, 1);
        assertEquals(2027, LectionaryRuleEngine.liturgicalYear(date));
        assertEquals("B", LectionaryRuleEngine.sundayCycle(2027));
    }
}
