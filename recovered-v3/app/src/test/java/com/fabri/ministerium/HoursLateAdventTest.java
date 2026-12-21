package com.fabri.ministerium;

import android.content.Context;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class HoursLateAdventTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private Calendar date(int year, int day) {
        Calendar c = Calendar.getInstance(); c.clear(); c.set(year, Calendar.DECEMBER, day, 12, 0); return c;
    }
    private List<HourEntry> hours(int year, int day) throws Exception {
        Calendar c = date(year, day);
        return DailyHoursRepository.hoursFor(context, LiturgicalResolver.resolve(context, c).temporalOffice, c);
    }
    private HoursNativeDocument read(int year, int day, String hour) throws Exception {
        HourEntry entry = hours(year, day).stream().filter(h -> h.key.equals(hour)).findFirst().get();
        String key = String.format(Locale.ROOT, "%04d-12-%02d", year, day);
        return HoursLateAdvent.document(context, key, entry.volume.id, entry.filePath, entry.fragment, entry.title, hour);
    }
    private String text(HoursNativeDocument doc) {
        assertNotNull(doc);
        StringBuilder s = new StringBuilder();
        for (HoursBlock b : doc.getBlocks()) { s.append(b.getTitle()).append('\n').append(b.getBody()).append('\n');
            for (HoursHymn hymn : b.getHymns()) s.append(hymn.getText()).append('\n'); }
        return s.toString();
    }
    @Test public void allEightCardsAvailableDecember17Through24WithOnlyLocalCorpus() throws Exception {
        for (int year : new int[]{2026, 2027}) for (int day = 16; day <= 24; day++) {
            assertEquals(year + "-12-" + day, 8, hours(year, day).size());
        }
    }
    @Test public void datedWeekdayHoursComposeHymnPsalmodyReadingAndPrayer() throws Exception {
        for (int year : new int[]{2026, 2027}) for (int day = 17; day <= 24; day++) {
            if (date(year, day).get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) continue;
            for (String hour : new String[]{"office", "lauds", "terce", "sext", "none", "vespers"}) {
                if (hour.equals("vespers") && (day == 24 || date(year, day).get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY)) continue;
                try {
                    HoursNativeDocument doc = read(year, day, hour);
                    assertTrue(doc.getBlocks().stream().anyMatch(b -> b.getType() == HoursBlockType.HYMN &&
                            (b.getBody().length() > 80 || (!b.getHymns().isEmpty() && b.getHymns().stream().allMatch(h -> h.getText().length() > 80)))));
                    assertTrue(doc.getBlocks().stream().anyMatch(b -> b.getType() == HoursBlockType.PSALMODY));
                    assertTrue(doc.getBlocks().stream().anyMatch(b -> b.getType() == HoursBlockType.PRAYER));
                    String text = text(doc);
                    assertFalse(text.contains("Año I:") && text.contains("Año II:"));
                    if (hour.equals("terce")) { assertTrue(text.contains("Los gentiles temerán")); assertFalse(text.contains("Acuérdate de nosotros, Señor")); }
                    if (hour.equals("sext")) { assertTrue(text.contains("Acuérdate de nosotros, Señor")); assertFalse(text.contains("Los gentiles temerán")); }
                    if (hour.equals("none")) { assertTrue(text.contains("Perdona los pecados")); assertFalse(text.contains("Los gentiles temerán")); }
                } catch (Throwable error) { throw new AssertionError(year + "-12-" + day + " / " + hour, error); }
            }
        }
    }
    @Test public void oAntiphonsRespectDateIncludingFirstAndSecondSundayVespers() throws Exception {
        String[] words = {"Sabiduría", "Adonai", "Renuevo", "Llave", "Sol", "Rey", "Emmanuel"};
        for (int year : new int[]{2026, 2027}) for (int day = 17; day <= 23; day++) {
            String text = text(read(year, day, "vespers"));
            assertTrue(year + "-12-" + day, text.toLowerCase(Locale.ROOT).contains(words[day - 17].toLowerCase(Locale.ROOT)));
        }
    }
    @Test public void december17And21KeepOnlyTheirSelectedReadingCycle() throws Exception {
        String even = text(read(2026, 17, "office"));
        assertTrue(even.contains("45, 1-13")); assertFalse(even.contains("40, 1-11"));
        String odd = text(read(2027, 17, "office"));
        assertTrue(odd.contains("40, 1-11")); assertFalse(odd.contains("45, 1-13"));
        assertTrue(text(read(2026, 21, "office")).contains("48, 12-21"));
        assertTrue(text(read(2027, 21, "office")).contains("42, 10-25"));
    }
    @Test public void sundayRemissionsIncludeReadingsAndBenedictusWithoutReplacingSundayPrayer() throws Exception {
        for (int[] pair : new int[][]{{2026,20},{2027,19}}) {
            HoursNativeDocument document = read(pair[0], pair[1], "office");
            String office = text(document);
            assertEquals(1, document.getBlocks().stream().filter(b -> b.getType() == HoursBlockType.FIRST_READING).count());
            assertEquals(1, document.getBlocks().stream().filter(b -> b.getType() == HoursBlockType.SECOND_READING).count());
            assertTrue(office.contains("alegres te cantamos"));
            assertTrue(office.contains("Señor, derrama tu gracia"));
            String lauds = text(read(pair[0], pair[1], "lauds"));
            assertTrue(lauds.contains("Benedictus") || lauds.contains("Bendito sea el Señor"));
            assertTrue(lauds.contains("Señor, derrama tu gracia"));
            assertFalse(lauds.contains("La antífona del cántico evangélico se toma"));
        }
    }

    @Test public void modernReaderActuallyRendersComposedLocalLauds() throws Exception {
        HourEntry entry = hours(2026, 17).stream().filter(h -> h.key.equals("lauds")).findFirst().get();
        android.content.Intent intent = new android.content.Intent()
                .putExtra(HoursV5ReaderActivity.EXTRA_VOLUME_ID, entry.volume.id)
                .putExtra(HoursV5ReaderActivity.EXTRA_FILE_PATH, entry.filePath)
                .putExtra(HoursV5ReaderActivity.EXTRA_FRAGMENT, entry.fragment)
                .putExtra(HoursV5ReaderActivity.EXTRA_TITLE, entry.title)
                .putExtra(HoursV5ReaderActivity.EXTRA_HOUR_KEY, entry.key)
                .putExtra(HoursV5ReaderActivity.EXTRA_LITURGICAL_DATE, "2026-12-17");
        org.robolectric.android.controller.ActivityController<HoursV5ReaderActivity> controller =
                org.robolectric.Robolectric.buildActivity(HoursV5ReaderActivity.class, intent).setup();
        HoursV5ReaderActivity activity = controller.get();
        String rendered = "";
        long end = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < end) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            rendered = visibleText(activity.getWindow().getDecorView());
            if (rendered.contains("renuevo del tronco de Jesé")) break;
            Thread.sleep(20);
        }
        assertTrue(rendered, rendered.contains("renuevo del tronco de Jesé"));
        assertTrue(rendered, rendered.contains("Salmo 86"));
        assertTrue(rendered, rendered.contains("creador y restaurador"));
        assertFalse(rendered.contains("Contenido no disponible"));
        controller.pause().stop().destroy();
    }
    private String visibleText(android.view.View view) {
        StringBuilder text = new StringBuilder();
        if (view instanceof android.widget.TextView) text.append(((android.widget.TextView) view).getText()).append('\n');
        if (view instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) view).getChildCount(); i++)
            text.append(visibleText(((android.view.ViewGroup) view).getChildAt(i)));
        return text.toString();
    }

    @Test public void december24UsesOwnLaudsAntiphonsAndChristmasFirstVespers() throws Exception {
        for (int year : new int[]{2026, 2027}) {
            String lauds = text(read(year, 24, "lauds"));
            assertTrue(lauds.contains("Tú, Belén")); assertTrue(lauds.contains("Levantaos, alzad la cabeza"));
            assertFalse(lauds.contains("Ant. 1. A ti, Señor, levanto mi alma"));
            HourEntry vespers = hours(year, 24).stream().filter(h -> h.key.equals("vespers")).findFirst().get();
            assertEquals("christmas", vespers.volume.id); assertEquals("Vísperas I", vespers.title);
        }
    }
}
