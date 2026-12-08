package com.fabri.ministerium;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Arrays;


/** Edits the same settings as the full preferences screen, in place. */
final class ReaderQuickSettings {
    private interface IntSetting { void accept(int value); }
    private interface StringSetting { void accept(String value); }

    private ReaderQuickSettings() {}

    static void show(Activity activity) {
        View reader = activity.findViewById(android.R.id.content);
        Runnable refresh = () -> refresh(reader);
        ScrollView scroll = new ScrollView(activity);
        LinearLayout rows = new LinearLayout(activity);
        rows.setOrientation(LinearLayout.VERTICAL);
        int margin = NativeUi.dp(activity, 20);
        rows.setPadding(margin, 0, margin, margin);
        scroll.addView(rows);
        option(activity, rows, "Tamaño de letra", new String[]{"90 %", "110 %", "130 %", "160 %"},
                new int[]{90, 110, 130, 160}, ReaderPreferences.textZoom(activity),
                value -> ReaderPreferences.setTextZoom(activity, value), refresh);
        option(activity, rows, "Interlineado", new String[]{"1,25", "1,4", "1,65", "2,0"},
                new int[]{125, 140, 165, 200}, Math.round(100 * ReaderPreferences.lineHeight(activity)),
                value -> ReaderPreferences.setLineHeight(activity, value / 100f), refresh);
        option(activity, rows, "Tipografía", new String[]{"Serif", "Sans serif", "Palatino", "Monoespaciada"},
                new String[]{ReaderPreferences.SERIF, ReaderPreferences.SANS, ReaderPreferences.PALATINO, ReaderPreferences.MONO},
                ReaderPreferences.family(activity), value -> ReaderPreferences.setFamily(activity, value), refresh);
        option(activity, rows, "Márgenes", new String[]{"Estrecho", "Estándar", "Amplio"},
                new String[]{ReaderPreferences.MARGIN_NARROW, ReaderPreferences.MARGIN_STANDARD, ReaderPreferences.MARGIN_WIDE},
                ReaderPreferences.margin(activity), value -> ReaderPreferences.setMargin(activity, value), refresh);
        option(activity, rows, "Tema", new String[]{"Sistema", "Claro", "Sepia", "Oscuro"},
                new String[]{ThemeUtils.SYSTEM, ThemeUtils.LIGHT, ThemeUtils.SEPIA, ThemeUtils.DARK},
                ThemeUtils.getMode(activity), value -> ThemeUtils.setMode(activity, value), refresh);
        new AlertDialog.Builder(activity).setTitle("Preferencias de lectura").setView(scroll)
                .setPositiveButton("Listo", null)
                .setNeutralButton("Restablecer", (dialog, which) -> {
                    ReaderPreferences.reset(activity);
                    ThemeUtils.setMode(activity, ThemeUtils.SYSTEM);
                    refresh.run();
                }).show();
    }

    private static void option(Activity activity, LinearLayout rows, String label,
                               String[] labels, String[] values, String selected,
                               StringSetting save, Runnable refresh) {
        int[] indices = new int[values.length];
        for (int i = 0; i < indices.length; i++) indices[i] = i;
        option(activity, rows, label, labels, indices, Arrays.asList(values).indexOf(selected),
                index -> save.accept(values[index]), refresh);
    }

    private static void option(Activity activity, LinearLayout rows, String label,
                               String[] labels, int[] values, int selected,
                               IntSetting save, Runnable refresh) {
        Button button = new Button(activity);
        int[] current = {-1};
        for (int i = 0; i < values.length; i++) if (values[i] == selected) current[0] = i;
        updateLabel(button, label, labels, current[0]);
        button.setAllCaps(false);
        rows.addView(button);
        button.setOnClickListener(view -> {
            AlertDialog choices = new AlertDialog.Builder(activity).setTitle(label)
                    .setSingleChoiceItems(labels, current[0], (dialog, index) -> {
                        current[0] = index;
                        save.accept(values[index]);
                        updateLabel(button, label, labels, index);
                        dialog.dismiss();
                        refresh.run();
                    }).setNegativeButton("Cancelar", null).create();
            choices.show();
        });
    }

    private static void updateLabel(TextView button, String label, String[] values, int selected) {
        button.setText(selected < 0 ? label : label + " · " + values[selected]);
    }

    private static void refresh(View view) {
        NativeUi.refreshReader(view);
        refreshWebViews(view);
    }

    private static void refreshWebViews(View view) {
        if (view instanceof WebView) ReaderPreferences.preview(view.getContext(), (WebView) view);
        else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) refreshWebViews(group.getChildAt(i));
        }
    }
}
