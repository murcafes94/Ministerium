package com.fabri.ministerium;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

final class ProjectIssues {
    private static final Uri ISSUES = Uri.parse("https://github.com/murcafes94/Ministerium/issues");

    private ProjectIssues() {}

    static void show(Activity activity) {
        String[] choices = {"Error técnico", "Error de contenido", "Sugerencia", "Consultar incidencias"};
        new AlertDialog.Builder(activity).setTitle("Ayuda y colaboración")
                .setItems(choices, (dialog, index) -> {
                    if (index == 3) open(activity, ISSUES);
                    else new AlertDialog.Builder(activity).setTitle(choices[index])
                            .setMessage("GitHub abrirá un borrador. Revisa lo que escribas y evita incluir datos personales antes de publicarlo.")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Abrir borrador", (d, which) -> open(activity,
                                    ISSUES.buildUpon().appendPath("new")
                                            .appendQueryParameter("title", choices[index] + " · ")
                                            .appendQueryParameter("body", "Módulo:\n\nReferencia (opcional):\n\nDescripción:\n")
                                            .build())).show();
                }).setNegativeButton("Cerrar", null).show();
    }

    private static void open(Activity activity, Uri uri) {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(activity, "No hay un navegador disponible.", Toast.LENGTH_SHORT).show();
        }
    }
}
