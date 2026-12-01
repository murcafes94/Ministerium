package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import java.util.Arrays;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class LiturgicalPrecedenceTest {
    @Test public void retainsTemporalDayWhenCalendarIncludesACommemoration() {
        LiturgicalEvent commemoration = new LiturgicalEvent("20270211", "Conmemoración", "m*", "", "");
        LiturgicalEvent temporal = new LiturgicalEvent("20270211", "Temporal", "", "", "");
        assertFalse(commemoration.isOptionalMemorial());
        assertEquals("Conmemoración facultativa", commemoration.rankLabel());
        assertSame(temporal, LiturgicalResolver.primaryEvent(Arrays.asList(commemoration, temporal)));
    }

    @Test public void honorsFeastAlreadyAssignedByCalendarToSunday() {
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(2026, Calendar.JANUARY, 11, 12, 0);
        LectionaryRuleEngine.Selection selection =
                LectionaryRuleEngine.resolve(RuntimeEnvironment.getApplication(), date);
        assertEquals("Fiesta", selection.kind);
        assertEquals("tres lecturas asignadas a la celebración", selection.rule);
    }
}
