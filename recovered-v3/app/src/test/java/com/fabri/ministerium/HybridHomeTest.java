package com.fabri.ministerium;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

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

    private static void verifyHome() {
        try (org.robolectric.android.controller.ActivityController<MainActivityV5> controller =
                     Robolectric.buildActivity(MainActivityV5.class).setup()) {
            MainActivityV5 home = controller.get();
            View content = home.findViewById(android.R.id.content);
            assertNotNull(findText(content, "Horas de hoy"));
            assertNotNull(findText(content, "Leccionario"));
            assertNotNull(findText(content, "Biblioteca de módulos"));
            assertNotNull(findText(content, "Disponibilidad offline"));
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
