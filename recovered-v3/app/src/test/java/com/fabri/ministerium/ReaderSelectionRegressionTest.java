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
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test public void tappingAnExistingHighlightOpensItsMenuAndUndoRetainsOtherRanges() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        TextView text = new TextView(activity);
        activity.setContentView(text);
        ReaderContext context = new ReaderContext("Horas", "hours:test:salmo", "Laudes", "Salmo", "Horas", false);
        text.setText("paz y paz");
        StudyEntry first = highlight("hours-first", context.sourceKey, "paz", 0);
        StudyEntry second = highlight("hours-second", context.sourceKey, "paz y", 0);
        StudyEntry third = highlight("hours-third", context.sourceKey, "paz", 6);
        for (StudyEntry entry : java.util.Arrays.asList(first, second, third)) StudyStore.save(activity, entry);
        TextViewReaderChrome.attachStudy(activity, text, context);
        text.measure(android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(100, android.view.View.MeasureSpec.EXACTLY));
        text.layout(0, 0, 400, 100);
        float x = text.getTotalPaddingLeft() + text.getLayout().getPrimaryHorizontal(7);
        float y = text.getTotalPaddingTop() + text.getLayout().getLineBaseline(0) - 3f;
        assertEquals(7, text.getOffsetForPosition(x, y));
        long now = android.os.SystemClock.uptimeMillis();
        android.view.MotionEvent down = android.view.MotionEvent.obtain(now, now, 0, x, y, 0);
        android.view.MotionEvent up = android.view.MotionEvent.obtain(now, now + 30, 1, x, y, 0);
        text.dispatchTouchEvent(down);
        text.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
        org.junit.Assert.assertNotNull(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog());
        assertEquals(java.util.Collections.singletonList("hours-third"),
                TextViewReaderChrome.highlightIdsAt(text.getText(), 6));

        StudyEntry deleted = TextViewReaderChrome.deleteHighlight(activity, text, first.id);
        assertEquals(java.util.Collections.singletonList("hours-second"),
                TextViewReaderChrome.highlightIdsAt(text.getText(), 1));
        assertEquals(2, StudyStore.forSource(activity, context.sourceKey).size());
        org.junit.Assert.assertNotNull(deleted);
        deleted.body = "Una nota";
        deleted.color = "red";
        org.junit.Assert.assertTrue(TextViewReaderChrome.saveHighlight(activity, text, deleted));

        Activity reopened = Robolectric.buildActivity(Activity.class).setup().get();
        TextView restored = new TextView(reopened);
        restored.setText("paz y paz");
        TextViewReaderChrome.attachStudy(reopened, restored, context);
        assertEquals(2, TextViewReaderChrome.highlightIdsAt(restored.getText(), 1).size());
        StudyEntry saved = StudyStore.forSource(reopened, context.sourceKey).stream()
                .filter(entry -> first.id.equals(entry.id)).findFirst().get();
        assertEquals("Una nota", saved.body);
        assertEquals("red", saved.color);
        assertEquals(0, saved.startOffset);
    }

    private static StudyEntry highlight(String id, String section, String quote, int start) {
        StudyEntry entry = new StudyEntry();
        entry.id = id;
        entry.type = StudyEntry.HIGHLIGHT;
        entry.sourceKey = section;
        entry.semanticUnitId = section;
        entry.quote = quote;
        entry.startOffset = start;
        entry.endOffset = start + quote.length();
        return entry;
    }
}
