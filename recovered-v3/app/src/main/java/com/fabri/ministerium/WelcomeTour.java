package com.fabri.ministerium;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

final class WelcomeTour {
    private static final String[] TITLES = {
            "Bienvenido a Ministerium", "Biblia y estudio de la Palabra",
            "Liturgia y oración de la Iglesia", "Lectio y escritos personales",
            "Formación y estudio", "Funcionamiento offline y privacidad"
    };
    private static final String[] PAGES = {
            "Ministerium reúne recursos católicos de oración, formación y estudio.",
            "Desde Biblia puedes leer pasajes, seguir referencias y consultar el diccionario local.",
            "Consulta las Horas, las lecturas y el calendario desde Inicio.",
            "Lectio te permite guardar y reanudar tu oración personal en este dispositivo.",
            "Encuentra documentos, Derecho Canónico y tus anotaciones en Mi estudio.",
            "Los recursos instalados se pueden consultar sin conexión. Desde Ajustes puedes cambiar el tema y revisar la cobertura offline."
    };

    private WelcomeTour() {}

    static boolean shouldOffer(boolean seen, long firstInstall, long lastUpdate) {
        return !seen && firstInstall > 0 && firstInstall == lastUpdate;
    }

    static void maybeShow(Activity activity) {
        android.content.SharedPreferences prefs = activity.getSharedPreferences("welcome_tour", 0);
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            if (shouldOffer(prefs.getBoolean("seen", false), info.firstInstallTime, info.lastUpdateTime)) {
                prefs.edit().putBoolean("seen", true).apply();
                show(activity);
            }
        } catch (PackageManager.NameNotFoundException ignored) {
            // The tour stays available in Settings.
        }
    }

    static void show(Activity activity) { showPage(activity, 0); }

    private static void showPage(Activity activity, int page) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity)
                .setTitle(TITLES[page]).setMessage(PAGES[page]);
        if (page + 1 < PAGES.length) {
            dialog.setNegativeButton("Omitir", null);
            dialog.setPositiveButton("Siguiente", (d, which) -> showPage(activity, page + 1));
        } else {
            dialog.setPositiveButton("Listo", null);
        }
        if (page > 0) dialog.setNeutralButton("Anterior", (d, which) -> showPage(activity, page - 1));
        dialog.show();
    }
}
