package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import java.util.Calendar;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class AdventHoursRegressionTest {
    @Test public void decemberThirdUsesItsOwnPrayerAndTheThursdayPsalms() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(2026, Calendar.DECEMBER, 3, 12, 0);
        LiturgicalDay day = LiturgicalResolver.resolve(context, date);
        HoursLink saint = HoursV5OfficePolicy.resolve(day).getDefaultOption().getOffice();
        assertTrue(saint.title.contains("FRANCISCO JAVIER"));
        assertFalse(DailyHoursRepository.hoursFor(context, saint, date)
                .stream().anyMatch(hour -> hour.key.equals("lauds")));

        HourEntry lauds = DailyHoursRepository.hoursFor(context, day.temporalOffice, date)
                .stream().filter(hour -> hour.key.equals("lauds")).findFirst().orElse(null);
        assertNotNull(lauds);
        List<CommonOfficeChoice> commons = SaintOfficeRepository.commonChoices(context, saint);
        assertEquals(1, commons.size());
        HoursNativeDocument document = HoursV5DocumentParser.memorial(context, lauds, saint, commons.get(0));
        String text = document.getBlocks().stream()
                .map(block -> block.getTitle() + "\n" + block.getBody())
                .collect(Collectors.joining("\n"));
        assertEquals(1L, document.getBlocks().stream()
                .filter(block -> block.getType() == HoursBlockType.HYMN).count());
        assertTrue(text.contains("Rey de los pastores"));
        assertTrue(text.contains("Misericordia, Dios mío, misericordia"));
        assertTrue(text.contains("Bendito sea el Señor, Dios de Israel"));
        assertTrue(text.contains("predicación de san Francisco Javier"));
        assertFalse(text.contains("Tiempo pascual:"));
        assertFalse(text.contains("Salmo 121"));
        assertFalse(text.contains("Salmo 126"));
        assertFalse(text.contains("Día 4 de diciembre"));
    }
}
