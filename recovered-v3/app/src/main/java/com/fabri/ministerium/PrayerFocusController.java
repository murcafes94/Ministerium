package com.fabri.ministerium;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/**
 * Gestiona una sesión de "No molestar" mientras se reza o se celebra.
 *
 * Se conserva el filtro que el usuario tenía antes de entrar y se restaura al
 * salir de la última pantalla litúrgica. Se usa PRIORITY para respetar las
 * excepciones que el propio usuario haya configurado en Android (alarmas,
 * contactos prioritarios, etc.).
 */
public final class PrayerFocusController {
    private static final String PREFS = "prayer_focus";
    private static final String ENABLED = "enabled";
    private static final String SESSION_ACTIVE = "session_active";
    private static final String PREVIOUS_FILTER = "previous_filter";

    private static int activeScreens;
    private static Integer processPreviousFilter;

    private PrayerFocusController() {}

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(ENABLED, false);
    }

    public static synchronized void setEnabled(Context context, boolean enabled) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(ENABLED, enabled).apply();
        // Solo restauramos si existe una sesión que Ministerium abrió. Desactivar
        // la preferencia nunca debe cambiar un No molestar puesto manualmente.
        if (!enabled && (activeScreens > 0 || prefs.getBoolean(SESSION_ACTIVE, false))) {
            restoreSession(context);
        }
    }

    public static boolean hasPolicyAccess(Context context) {
        NotificationManager manager = manager(context);
        return manager != null && manager.isNotificationPolicyAccessGranted();
    }

    public static void requestPolicyAccess(Context context) {
        try {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {}
    }

    /** Recupera una sesión que quedó activa por cierre forzado o muerte del proceso. */
    public static synchronized void recoverStaleSession(Context context) {
        if (activeScreens > 0) return;
        android.content.SharedPreferences prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(SESSION_ACTIVE, false)) return;
        if (!hasPolicyAccess(context)) return;
        restoreSession(context);
    }

    public static synchronized boolean enter(Context context) {
        return isEnabled(context) && enterExplicit(context);
    }

    static synchronized boolean enterExplicit(Context context) {
        if (!hasPolicyAccess(context)) return false;
        NotificationManager manager = manager(context);
        if (manager == null) return false;
        if (activeScreens == 0) {
            recoverStaleSession(context);
            if (context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getBoolean(SESSION_ACTIVE, false)) return false;
            processPreviousFilter = manager.getCurrentInterruptionFilter();
            boolean saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean(SESSION_ACTIVE, true)
                    .putInt(PREVIOUS_FILTER, processPreviousFilter).commit();
            if (!saved) {
                processPreviousFilter = null;
                return false;
            }
            try {
                manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            } catch (Exception ignored) {
                processPreviousFilter = null;
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putBoolean(SESSION_ACTIVE, false).remove(PREVIOUS_FILTER).apply();
                return false;
            }
        }
        activeScreens++;
        return true;
    }

    public static synchronized void exit(Context context) {
        if (activeScreens <= 0) return;
        activeScreens--;
        if (activeScreens > 0) return;
        restoreSession(context);
    }

    private static synchronized void restoreSession(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
        if (processPreviousFilter == null && !prefs.getBoolean(SESSION_ACTIVE, false)) {
            activeScreens = 0;
            return;
        }
        int previous = processPreviousFilter != null
                ? processPreviousFilter
                : prefs.getInt(PREVIOUS_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL);
        activeScreens = 0;
        processPreviousFilter = null;
        NotificationManager manager = manager(context);
        if (manager == null || !hasPolicyAccess(context)) return;
        try {
            // If the user changed the filter while praying, keep their newer choice.
            if (manager.getCurrentInterruptionFilter() == NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                manager.setInterruptionFilter(previous);
        } catch (Exception ignored) {
            return; // Retain the recorded filter for the next attempt.
        }
        prefs.edit().putBoolean(SESSION_ACTIVE, false).remove(PREVIOUS_FILTER).apply();
    }

    private static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }
}
