package com.fabri.ministerium;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.PointF;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

final class PdfAnnotations {
    private final Activity activity;
    private final ZoomImageView image;
    private final String asset;
    private final String title;
    private String key;
    private String reference;
    private PointF start;

    PdfAnnotations(Activity activity, ZoomImageView image, String asset, String title) {
        this.activity = activity;
        this.image = image;
        this.asset = asset;
        this.title = title;
        activity.findViewById(R.id.btnPdfAnnotations).setOnClickListener(v -> showActions());
    }

    void page(int zeroBasedPage) {
        image.setOnTouchListener(null);
        start = null;
        key = "pdf:" + asset + ":" + (zeroBasedPage + 1);
        reference = title + " · PDF " + (zeroBasedPage + 1);
        refresh();
    }

    private void showActions() {
        if (key == null) return;
        image.setOnTouchListener(null);
        start = null;
        refresh();
        new AlertDialog.Builder(activity).setTitle(reference)
                .setItems(new String[]{"Añadir nota", "Dibujar subrayado", "Ver anotaciones"}, (dialog, item) -> {
                    if (item == 0) editNote(null);
                    else if (item == 1) {
                        Toast.makeText(activity, "Arrastra sobre el texto de la página.", Toast.LENGTH_LONG).show();
                        image.setOnTouchListener((view, event) -> draw(event));
                    } else showEntries();
                }).setNegativeButton("Cerrar", null).show();
    }

    private boolean draw(MotionEvent event) {
        PointF end = image.pdfPoint(event.getX(), event.getY());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                start = end;
                break;
            case MotionEvent.ACTION_MOVE:
                if (start != null && end != null) drawLines(line(start, end));
                break;
            case MotionEvent.ACTION_UP:
                image.setOnTouchListener(null);
                if (start != null && end != null
                        && Math.hypot(start.x - end.x, start.y - end.y) >= 0.005) {
                    StudyEntry entry = entry(StudyEntry.HIGHLIGHT);
                    entry.title = "Subrayado";
                    entry.style = "underline";
                    entry.pdfLine = start.x + "," + start.y + "," + end.x + "," + end.y;
                    StudyStore.save(activity, entry);
                }
                refresh();
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
                image.setOnTouchListener(null);
                refresh();
                break;
            default:
                break;
        }
        return true;
    }

    private void showEntries() {
        List<StudyEntry> entries = StudyStore.forSource(activity, key);
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity).setTitle("Anotaciones de la página")
                .setNegativeButton("Cerrar", null);
        if (entries.isEmpty()) {
            dialog.setMessage("Todavía no hay anotaciones.");
        } else {
            String[] labels = new String[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                StudyEntry entry = entries.get(i);
                labels[i] = StudyEntry.NOTE.equals(entry.type) ? entry.body : entry.title;
            }
            dialog.setItems(labels, (ignored, item) -> {
                StudyEntry entry = entries.get(item);
                if (StudyEntry.NOTE.equals(entry.type)) editNote(entry);
                else new AlertDialog.Builder(activity).setMessage("¿Eliminar este subrayado?")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Eliminar", (confirm, button) -> delete(entry)).show();
            });
        }
        dialog.show();
    }

    private void editNote(StudyEntry existing) {
        EditText input = new EditText(activity);
        input.setHint("Nota de la página");
        input.setMinLines(3);
        if (existing != null) input.setText(existing.body);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setTitle("Nota PDF")
                .setView(input).setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) return;
                    StudyEntry entry = existing == null ? entry(StudyEntry.NOTE) : existing;
                    entry.title = reference;
                    entry.body = text;
                    StudyStore.save(activity, entry);
                });
        if (existing != null) builder.setNeutralButton("Eliminar", (dialog, which) -> delete(existing));
        builder.show();
    }

    private StudyEntry entry(String type) {
        StudyEntry entry = new StudyEntry();
        entry.type = type;
        entry.category = "PDF";
        entry.source = title;
        entry.sourceKey = key;
        entry.contentId = key;
        entry.reference = reference;
        return entry;
    }

    private void delete(StudyEntry entry) {
        StudyStore.delete(activity, entry.id);
        refresh();
    }

    private List<float[]> lines = new ArrayList<>();

    private void refresh() {
        lines = new ArrayList<>();
        for (StudyEntry value : StudyStore.forSource(activity, key)) {
            String[] fields = value.pdfLine.split(",");
            if (fields.length != 4) continue;
            try {
                float[] line = new float[4];
                for (int i = 0; i < 4; i++) {
                    line[i] = Float.parseFloat(fields[i]);
                    if (!(line[i] >= 0 && line[i] <= 1)) throw new NumberFormatException();
                }
                lines.add(line);
            } catch (NumberFormatException ignored) {
                // An invalid imported annotation does not affect the page.
            }
        }
        image.showPdfLines(lines);
    }

    private void drawLines(float[] preview) {
        List<float[]> visible = new ArrayList<>(lines);
        visible.add(preview);
        image.showPdfLines(visible);
    }

    private static float[] line(PointF start, PointF end) {
        return new float[]{start.x, start.y, end.x, end.y};
    }
}
