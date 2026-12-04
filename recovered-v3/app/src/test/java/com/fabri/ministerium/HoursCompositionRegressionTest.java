package com.fabri.ministerium;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static com.fabri.ministerium.HoursBlockType.*;
import static org.junit.Assert.assertEquals;

public class HoursCompositionRegressionTest {
    @Test public void memorialUsesACompletePairWhenTheProperResponsoryIsMissing() {
        HoursNativeDocument temporal = office("Feria", block(FIRST_READING, "Primera ferial"),
                block(RESPONSORY, "Respuesta primera"), block(SECOND_READING, "Segunda ferial"),
                block(RESPONSORY, "Respuesta ferial"), block(PRAYER, "Oración ferial"));
        HoursNativeDocument proper = office("Memoria", block(SECOND_READING, "Segunda propia"),
                block(PRAYER, "Oración propia"), block(RESPONSORY, "Respuesta fuera de lugar"));
        assertEquals("Segunda ferial", HoursV5Composition.compose("office", "M", temporal, proper)
                .getBlocks().get(2).getBody());
        HoursNativeDocument common = office("Común", block(SECOND_READING, "Segunda común"),
                block(RESPONSORY, "Respuesta común"));
        List<HoursBlock> result = HoursV5Composition.compose("office", "M", temporal, proper, common).getBlocks();
        assertEquals(Arrays.asList("Primera ferial", "Respuesta primera", "Segunda común",
                "Respuesta común", "Oración propia"), bodies(result));
    }

    @Test public void feastReplacesFirstReadingTogetherWithItsOwnResponsory() {
        HoursNativeDocument common = office("Común", block(FIRST_READING, "Primera común"),
                block(RESPONSORY, "Respuesta primera común"), block(SECOND_READING, "Segunda común"),
                block(RESPONSORY, "Respuesta segunda común"));
        HoursNativeDocument proper = office("Fiesta", block(FIRST_READING, "Primera propia"),
                block(RESPONSORY, "Respuesta propia"));
        assertEquals(Arrays.asList("Primera propia", "Respuesta propia", "Segunda común",
                "Respuesta segunda común"), bodies(HoursV5Composition.compose("office", "F", null, proper, common).getBlocks()));
    }

    @Test public void invitatoryUsesExplicitCommonWhenProperHasNoAntiphon() {
        HoursNativeDocument temporal = office("Feria", block(ANTIPHON, "Antífona ferial"),
                block(PSALMODY, "Salmo ferial"));
        HoursNativeDocument proper = office("Propio", block(PRAYER, "Oración"));
        HoursNativeDocument common = office("Común", block(ANTIPHON, "Antífona común"),
                block(PSALMODY, "Salmo común"));
        assertEquals(Arrays.asList("Antífona común", "Salmo ferial"),
                bodies(HoursV5Composition.compose("invitatory", "M", temporal, proper, common).getBlocks()));
    }

    @Test public void legacyOfficeCutsAtPrayerEvenIfAnotherAntiphonFollows() {
        String pair = "<p>SEGUNDA LECTURA</p><p>Lectura</p><p>RESPONSORIO</p><p>Respuesta</p>";
        assertEquals(pair, SaintOfficeRepository.secondReadingWithResponsory(
                pair + "<p>ORACIÓN</p><p>Oración</p><p>ANTÍFONAS DEL CÁNTICO EVANGÉLICO</p>"));
        assertEquals("", SaintOfficeRepository.secondReadingWithResponsory(
                "<p>SEGUNDA LECTURA</p><p>Lectura</p><p>ORACIÓN</p><p>RESPONSORIO</p>"));
    }

    private static List<String> bodies(List<HoursBlock> blocks) {
        java.util.ArrayList<String> result = new java.util.ArrayList<>();
        for (HoursBlock block : blocks) result.add(block.getBody());
        return result;
    }

    private static HoursBlock block(HoursBlockType type, String body) { return new HoursBlock(type, "", body); }
    private static HoursNativeDocument office(String title, HoursBlock... blocks) {
        return new HoursNativeDocument(title, Arrays.asList(blocks));
    }
}
