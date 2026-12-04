package com.fabri.ministerium;

import android.content.Context;

public final class LiturgyPreferences {
    private static final String PREFS = "liturgy_settings_v3";
    private static final String ORDAINED = "ordained_minister";

    private static final String CELEBRATION = "celebration_mode";

    public enum Mode {
        INDIVIDUAL("Recitación individual"),
        LAY("Comunidad presidida por un laico"),
        ORDAINED("Comunidad presidida por un sacerdote o diácono");

        public final String label;
        Mode(String label) { this.label = label; }
    }

    private LiturgyPreferences() {}

    public static Mode mode(Context context) {
        String value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(CELEBRATION, "");
        for (Mode mode : Mode.values()) if (mode.name().equals(value)) return mode;
        return Mode.INDIVIDUAL;
    }

    public static void setMode(Context context, Mode mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(CELEBRATION, mode.name())
                .putBoolean(ORDAINED, mode == Mode.ORDAINED).apply();
    }

    static void choose(android.app.Activity activity, Runnable changed) {
        Mode[] modes = Mode.values();
        String[] names = new String[modes.length];
        for (int i = 0; i < modes.length; i++) names[i] = modes[i].label;
        new android.app.AlertDialog.Builder(activity).setTitle("Modalidad de celebración")
                .setSingleChoiceItems(names, mode(activity).ordinal(), (dialog, index) -> {
                    setMode(activity, modes[index]);
                    dialog.dismiss();
                    changed.run();
                }).setNegativeButton("Cerrar", null).show();
    }

    public static boolean isOrdained(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(ORDAINED, false);
    }

    public static void setOrdained(Context context, boolean ordained) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(ORDAINED, ordained).apply();
    }
}
