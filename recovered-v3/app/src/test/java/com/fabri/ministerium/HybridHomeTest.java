package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.AlertDialog;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.robolectric.Shadows.shadowOf;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class HybridHomeTest {
    @Test @Config(qualifiers = "w360dp-h640dp")
    public void featuresRemainReachableOnPhone() {
        verifyHome();
    }

    @Test @Config(qualifiers = "w800dp-h900dp")
    public void featuresRemainReachableOnTablet() {
        verifyHome();
    }

    @Test public void connectivityAndLibraryAreReachableViaSettings() {
        try (org.robolectric.android.controller.ActivityController<SettingsActivity> controller =
                     Robolectric.buildActivity(SettingsActivity.class).setup()) {
            SettingsActivity settings = controller.get();
            settings.findViewById(R.id.cardOfflineAdministration).performClick();
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            assertNotNull(dialog);
            assertEquals("Disponibilidad offline", dialog.getListView().getAdapter().getItem(1));
            dialog.getListView().performItemClick(null, 1, 1);
            assertEquals("coverage", shadowOf(settings).getNextStartedActivity()
                    .getStringExtra("administration"));
        }
    }

    private static void verifyHome() {
        try (org.robolectric.android.controller.ActivityController<MainActivityV5> controller =
                     Robolectric.buildActivity(MainActivityV5.class).setup()) {
            MainActivityV5 home = controller.get();
            View content = home.findViewById(android.R.id.content);
            assertNotNull(findText(content, "Horas de hoy"));
            assertNotNull(findText(content, "Leccionario"));
            assertNull(findText(content, "Disponibilidad offline"));
            View settingsCard = findText(content, "Ajustes");
            assertNotNull(settingsCard);
            View target = settingsCard;
            while (!target.isClickable() && target.getParent() instanceof View) target = (View) target.getParent();
            target.performClick();
            assertEquals(SettingsActivity.class.getName(),
                    shadowOf(home).getNextStartedActivity().getComponent().getClassName());
            assertEquals("Ministerium Test", home.getString(R.string.app_name));
        }
    }

    private static View findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                View match = findText(group.getChildAt(index), text);
                if (match != null) return match;
            }
        }
        return null;
    }
}
