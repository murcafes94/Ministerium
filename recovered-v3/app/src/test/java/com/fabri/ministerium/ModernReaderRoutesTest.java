package com.fabri.ministerium;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.text.Selection;
import android.text.Spannable;
import android.view.ActionMode;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ModernReaderRoutesTest {
    @Test public void globalNavigationOpensModernHoursAndHome() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        GlobalNavigationDialog.show(activity);
        Dialog dialog = ShadowDialog.getLatestDialog();
        ListView list = findList(dialog.getWindow().getDecorView());
        assertNotNull(list);
        list.performItemClick(null, 3, 3);
        assertEquals(HoursV5Activity.class.getName(),
                Shadows.shadowOf(activity).getNextStartedActivity().getComponent().getClassName());
        GlobalNavigationDialog.show(activity);
        findList(ShadowDialog.getLatestDialog().getWindow().getDecorView()).performItemClick(null, 0, 0);
        Intent home = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(MainActivityV5.class.getName(), home.getComponent().getClassName());
        assertTrue((home.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0);
    }

    @Test public void calendarUsesModernHoursAndPreservesSelectedDate() throws Exception {
        LiturgicalCalendarActivity calendar = Robolectric.buildActivity(LiturgicalCalendarActivity.class).setup().get();
        Calendar date = Calendar.getInstance(); date.clear(); date.set(2026, Calendar.DECEMBER, 17);
        java.lang.reflect.Method open = LiturgicalCalendarActivity.class.getDeclaredMethod("openHours", Calendar.class);
        open.setAccessible(true); open.invoke(calendar, date);
        Intent intent = Shadows.shadowOf(calendar).getNextStartedActivity();
        assertEquals(HoursV5Activity.class.getName(), intent.getComponent().getClassName());
        assertEquals(2026, intent.getIntExtra(HoursV5Activity.EXTRA_YEAR, -1));
        assertEquals(Calendar.DECEMBER, intent.getIntExtra(HoursV5Activity.EXTRA_MONTH, -1));
        assertEquals(17, intent.getIntExtra(HoursV5Activity.EXTRA_DAY, -1));
    }

    @Test public void nativeSelectionKeepsPlatformCopyAndShareWithoutDuplicates() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        TextView text = new TextView(activity);
        text.setText("Primera paz última");
        ReaderContext context = new ReaderContext("Horas", "selection:test", "Laudes", "Salmo", "Horas", false);
        TextViewReaderChrome.attachStudy(activity, text, context);
        Selection.setSelection((Spannable) text.getText(), 8, 11);
        ActionMode.Callback callback = text.getCustomSelectionActionModeCallback();
        Menu menu = new PopupMenu(activity, text).getMenu();
        menu.add(Menu.NONE, android.R.id.copy, 0, "Copy");
        menu.add(Menu.NONE, android.R.id.shareText, 1, "Share");
        callback.onCreateActionMode(null, menu);
        int count = menu.size();
        callback.onCreateActionMode(null, menu);
        assertEquals(count, menu.size());
        assertNotNull(menu.findItem(9401)); // Shared highlight, not a module-specific action.
        ActionMode mode = new ActionMode() {
            public void setTitle(CharSequence title) {} public void setTitle(int id) {}
            public void setSubtitle(CharSequence title) {} public void setSubtitle(int id) {}
            public void setCustomView(View view) {} public void invalidate() {} public void finish() {}
            public Menu getMenu() { return menu; } public CharSequence getTitle() { return ""; }
            public CharSequence getSubtitle() { return ""; } public View getCustomView() { return null; }
            public android.view.MenuInflater getMenuInflater() { return new android.view.MenuInflater(activity); }
        };
        assertTrue(callback.onActionItemClicked(mode, menu.findItem(android.R.id.copy)));
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                activity.getSystemService(Context.CLIPBOARD_SERVICE);
        assertEquals("paz", clipboard.getPrimaryClip().getItemAt(0).getText().toString());
        assertTrue(callback.onActionItemClicked(mode, menu.findItem(android.R.id.shareText)));
        Intent chooser = Shadows.shadowOf(activity).getNextStartedActivity();
        Intent send = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals(Intent.ACTION_SEND, send.getAction());
        assertEquals("paz", send.getStringExtra(Intent.EXTRA_TEXT));
    }

    @Test public void complineOffersStudyAndRestoresHighlightAfterRecreation() {
        Intent intent = new Intent().putExtra(HoursV5ComplineActivity.EXTRA_YEAR, 2026)
                .putExtra(HoursV5ComplineActivity.EXTRA_MONTH, Calendar.DECEMBER)
                .putExtra(HoursV5ComplineActivity.EXTRA_DAY, 8);
        HoursV5ComplineActivity first = Robolectric.buildActivity(HoursV5ComplineActivity.class, intent).setup().get();
        TextView block = findBody(first.getWindow().getDecorView());
        assertNotNull("Native Compline must expose a study selection callback", block);
        Calendar date = Calendar.getInstance(); date.clear(); date.set(2026, Calendar.DECEMBER, 8);
        String key = HoursV5ComplineActivity.studySourceKey(date, "INVOCACIÓN", "Invocación inicial");
        StudyEntry entry = new StudyEntry(); entry.id = "compline-invocation-test";
        entry.type = StudyEntry.HIGHLIGHT; entry.sourceKey = key;
        entry.quote = "Dios mío"; entry.anchorText = entry.quote;
        StudyStore.save(first, entry);
        first.finish();
        HoursV5ComplineActivity reopened = Robolectric.buildActivity(HoursV5ComplineActivity.class, intent).setup().get();
        assertTrue("Reopening the date restores the same highlight",
                hasHighlight(reopened.getWindow().getDecorView(), entry.id));
    }

    private static ListView findList(View view) {
        if (view instanceof ListView) return (ListView) view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            ListView found = findList(((ViewGroup) view).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }
    private static TextView findBody(View view) {
        if (view instanceof TextView && ((TextView) view).getCustomSelectionActionModeCallback() != null)
            return (TextView) view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            TextView found = findBody(((ViewGroup) view).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }
    private static boolean hasHighlight(View view, String id) {
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            for (int i = 0; i < text.length(); i++)
                if (TextViewReaderChrome.highlightIdsAt(text, i).contains(id)) return true;
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            if (hasHighlight(((ViewGroup) view).getChildAt(i), id)) return true;
        return false;
    }
}
