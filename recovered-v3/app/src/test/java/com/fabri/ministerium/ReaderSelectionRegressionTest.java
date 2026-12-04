package com.fabri.ministerium;

import android.app.Activity;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.widget.PopupMenu;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ReaderSelectionRegressionTest {
    @Test public void preparingWebSelectionAgainDoesNotDuplicateTheMenu() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Menu menu = new PopupMenu(activity, new TextView(activity)).getMenu();
        ReaderContext chapter = new ReaderContext("Biblia", "bible:0:1", "Génesis", "Gn 1",
                "Biblia", false);
        UniversalSelectionMenu.populateActions(menu, chapter);
        int actions = menu.size();
        int nested = menu.getItem(actions - 1).getSubMenu().size();
        UniversalSelectionMenu.populateActions(menu, chapter);
        assertEquals(actions, menu.size());
        assertEquals(nested, menu.getItem(actions - 1).getSubMenu().size());
    }

    @Test public void existingQuotesStillRestoreAndNewOffsetsSelectTheIntendedOccurrence() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        TextView text = new TextView(activity);
        text.setText("paz y paz");
        StudyEntry prior = new StudyEntry();
        prior.quote = "paz";
        TextViewReaderChrome.applyHighlight(text, prior);
        StudyEntry second = new StudyEntry();
        second.anchorText = "paz";
        second.startOffset = 6;
        TextViewReaderChrome.applyHighlight(text, second);
        Spanned result = (Spanned) text.getText();
        assertEquals("paz y paz", result.toString());
        assertEquals(2, result.getSpans(0, result.length(), ForegroundColorSpan.class).length);
        BackgroundColorSpan[] spans = result.getSpans(0, result.length(), BackgroundColorSpan.class);
        assertEquals(2, spans.length);
        assertEquals(6, result.getSpanStart(spans[1]));
    }
}
