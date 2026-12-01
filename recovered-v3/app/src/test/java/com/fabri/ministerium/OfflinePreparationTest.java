package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class OfflinePreparationTest {
    @Test public void supportsThirtyDaysByDefaultAndAllConfiguredPeriods() {
        Context context = RuntimeEnvironment.getApplication();
        SharedPreferences prefs = context.getSharedPreferences("hybrid_preferences", Context.MODE_PRIVATE);
        OfflinePreparation preparation = new OfflinePreparation(context);
        assertEquals(30, preparation.days());
        for (int period : new int[]{2, 7, 30, 365}) {
            prefs.edit().putInt("offline_days", period).apply();
            assertEquals(period, preparation.days());
        }
        prefs.edit().putInt("offline_days", -1).apply();
        assertEquals(30, preparation.days());
        assertTrue(preparation.includes("formation"));
    }

    @Test public void offlinePreparationCompletesWithoutNeedingNetwork() {
        Context context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences("hybrid_preferences", Context.MODE_PRIVATE)
                .edit().putInt("mode", 2).putInt("offline_days", 2).apply();
        int[] completed = {0};
        OfflinePreparation.prepare(context, Calendar.getInstance(), (done, total) -> {
            assertEquals(2, total);
            assertEquals(++completed[0], done);
        });
        assertFalse(HybridAccessPolicy.allowsNetwork(context));
        assertEquals(2, completed[0]);
    }
}
