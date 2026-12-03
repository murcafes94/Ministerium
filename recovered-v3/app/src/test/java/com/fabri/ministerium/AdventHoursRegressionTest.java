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
    @Test public void followsAlternativeHymnsInLaudsAndVespersAcrossTheAdventWeek() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        for (int day : new int[]{3, 4}) {
            Calendar date = Calendar.getInstance();
            date.clear();
            date.set(2026, Calendar.DECEMBER, day, 12, 0);
            HoursLink temporal = LiturgicalResolver.resolve(context, date).temporalOffice;
            assertNotNull(temporal);
            for (String hour : new String[]{"lauds", "vespers"}) {
                HourEntry entry = DailyHoursRepository.hoursFor(context, temporal, date)
                        .stream().filter(candidate -> candidate.key.equals(hour)).findFirst().orElse(null);
                assertNotNull(entry);
                java.io.File root = EpubUtils.ensureExtracted(context, entry.volume);
                java.io.File file = new java.io.File(root, entry.filePath);
                String html = new String(java.nio.file.Files.readAllBytes(file.toPath()),
                        java.nio.charset.StandardCharsets.UTF_8);
                HoursNativeDocument document = HoursV5DocumentParser.parse(entry.title,
                        html, entry.fragment, entry.scrollText, file, root);
                List<HoursBlock> hymns = document.getBlocks().stream()
                        .filter(block -> !block.getHymns().isEmpty()).collect(Collectors.toList());
                assertEquals(1, hymns.size());
                List<HoursHymn> alternatives = hymns.get(0).getHymns();
                assertEquals(2, alternatives.size());
                if ("lauds".equals(hour)) {
                    assertEquals("Ven, Señor, no tardes", alternatives.get(0).getTitle());
                    assertEquals("Una clara voz resuena", alternatives.get(1).getTitle());
                    assertTrue(alternatives.get(0).getText().contains("El mundo muere de frío"));
                } else {
                    assertEquals("Éste es el tiempo en que llegas", alternatives.get(0).getTitle());
                    assertEquals("Jesucristo, Palabra del Padre", alternatives.get(1).getTitle());
                }
                for (HoursHymn option : alternatives) {
                    assertTrue(option.getText().startsWith(option.getTitle()));
                    assertTrue(option.getText().contains("Amén"));
                    assertFalse(option.getText().contains("O bien:"));
                }
                assertFalse(alternatives.get(0).getText().contains(alternatives.get(1).getTitle()));
                assertFalse(document.getBlocks().stream().anyMatch(block ->
                        block.getType() == HoursBlockType.PRAYER
                                && block.getTitle().equalsIgnoreCase("ORACIÓN DE UN ENFERMO")));
            }
        }
    }
}
