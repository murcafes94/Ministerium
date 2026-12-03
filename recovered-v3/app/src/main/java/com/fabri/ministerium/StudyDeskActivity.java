package com.fabri.ministerium;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudyDeskActivity extends ThemedActivity {
    public static final String EXTRA_QUERY = "study_query";
    private static final int EXPORT_STUDY = 91;
    private static final int EXPORT_MARKDOWN = 0;
    private static final int EXPORT_JSON = 1;
    private static final int EXPORT_OBSIDIAN = 2;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText input;
    private TextView status;
    private ProgressBar progress;
    private ListView list;
    private List<DeskRow> rows = new ArrayList<>();
    private DeskRow firstPanel;
    private int searchGeneration;
    private int exportFormat = EXPORT_MARKDOWN;

    @Override protected void onCreate(Bundle state) {
        ThemeUtils.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_study_desk);
        input = findViewById(R.id.inputStudyQuery);
        status = findViewById(R.id.txtStudyDeskStatus);
        progress = findViewById(R.id.studyDeskProgress);
        list = findViewById(R.id.listStudyDeskResults);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnStudyDeskRun).setOnClickListener(v -> search());
        findViewById(R.id.btnStudyExport).setOnClickListener(v -> chooseExport());
        findViewById(R.id.btnStudyHistory).setOnClickListener(v -> showSearchHistory());
        input.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) { search(); return true; }
            return false;
        });
        list.setOnItemClickListener((parent, view, position, id) -> open(rows.get(position)));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            selectPanel(rows.get(position));
            return true;
        });
        String initial = getIntent().getStringExtra(EXTRA_QUERY);
        if (initial != null && !initial.trim().isEmpty()) {
            input.setText(initial);
            search();
        } else {
            int count = StudyStore.all(this).size();
            status.setText("Busca un tema, referencia o etiqueta. Mi estudio contiene "
                    + count + (count == 1 ? " anotación." : " anotaciones."));
        }
    }

    private void showSearchHistory() {
        List<String> queries = StudySearchHistory.read(this);
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.study_search_history).setNegativeButton("Cerrar", null);
        if (queries.isEmpty()) {
            dialog.setMessage("Todavía no hay consultas guardadas.");
        } else {
            dialog.setItems(queries.toArray(new String[0]), (view, index) -> {
                input.setText(queries.get(index));
                search();
            }).setNeutralButton("Borrar historial", (view, button) ->
                    StudySearchHistory.clear(this));
        }
        dialog.show();
    }

    private void search() {
        String query = input.getText().toString().trim();
        if (query.length() < 2) {
            Toast.makeText(this, "Escribe al menos dos caracteres.", Toast.LENGTH_SHORT).show();
            return;
        }
        int generation = ++searchGeneration;
        StudySearchHistory.record(this, query);
        ReferenceParser.Target reference = ReferenceParser.parse(this, query);
        if (reference != null) {
            progress.setVisibility(View.GONE);
            startActivity(new Intent(this, SearchActivity.class)
                    .putExtra(SearchActivity.EXTRA_INITIAL_QUERY, query));
            return;
        }
        firstPanel = null;
        progress.setVisibility(View.VISIBLE);
        status.setText("Buscando en la biblioteca local y en Mi estudio…");
        executor.submit(() -> {
            List<DeskRow> found = new ArrayList<>();
            try {
                for (LibrarySearch.Match match : LibrarySearch.search(
                        getApplicationContext(), query, null, false, true, 120)) {
                    SearchResult result = match.result;
                    found.add(new DeskRow(source(result), match.reason(),
                            result.title, result.snippet, result, null));
                }
            } catch (Exception ignored) {}
            String wanted = normalize(query);
            for (StudyEntry entry : StudyStore.all(getApplicationContext())) {
                StringBuilder personal = new StringBuilder(entry.title).append(' ')
                        .append(entry.reference).append(' ').append(entry.quote).append(' ')
                        .append(entry.body).append(' ').append(entry.contentId);
                for (String tag : entry.tags) personal.append(' ').append(tag);
                if (!normalize(personal.toString()).contains(wanted)) continue;
                found.add(new DeskRow("Mi estudio · " + entry.category,
                        "Coincide con una nota, reflexión, etiqueta o subrayado personal",
                        entry.title.isEmpty() ? entry.reference : entry.title,
                        entry.body.isEmpty() ? entry.quote : entry.body, null, entry));
            }
            java.util.Collections.sort(found, (left, right) -> left.source.compareTo(right.source));
            runOnUiThread(() -> {
                if (!isDestroyed() && generation == searchGeneration) display(found);
            });
        });
    }

    private void display(List<DeskRow> found) {
        rows = found;
        List<Map<String, String>> display = new ArrayList<>();
        for (DeskRow row : rows) display.add(Rows.row(row.title,
                row.source + "\n" + row.reason + "\n" + row.snippet));
        list.setAdapter(Rows.adapter(this, display));
        progress.setVisibility(View.GONE);
        status.setText(rows.isEmpty() ? "No se encontraron coincidencias locales."
                : rows.size() + (rows.size() == 1 ? " resultado" : " resultados")
                + " agrupados por fuente. Mantén pulsados dos para compararlos.");
    }

    private void open(DeskRow row) {
        if (row.study != null) {
            StringBuilder message = new StringBuilder();
            if (!row.study.quote.isEmpty()) message.append('“').append(row.study.quote)
                    .append("”\n\n");
            if (!row.study.body.isEmpty()) message.append(row.study.body);
            if (!row.study.tags.isEmpty()) {
                message.append("\n\nEtiquetas: ");
                for (int i = 0; i < row.study.tags.size(); i++) {
                    if (i > 0) message.append(", ");
                    message.append(row.study.tags.get(i));
                }
            }
            if (!row.study.contentId.isEmpty()) {
                message.append("\n\nID: ").append(row.study.contentId);
            }
            new AlertDialog.Builder(this).setTitle(row.title)
                    .setMessage(message.toString()).setPositiveButton("Cerrar", null).show();
            return;
        }
        SearchActivity.openResult(this, row.result);
    }

    private void selectPanel(DeskRow row) {
        if (firstPanel == null) {
            firstPanel = row;
            status.setText("En el primer panel: " + row.title + ". Mantén pulsado otro resultado.");
            return;
        }
        DeskRow left = firstPanel;
        firstPanel = null;
        if (left == row) {
            status.setText("Comparación cancelada.");
            return;
        }
        status.setText("Abriendo los textos locales…");
        executor.submit(() -> {
            String leftText = panelText(left);
            String rightText = panelText(row);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                status.setText("Mantén pulsados dos resultados para compararlos.");
                showPanels(left, leftText, row, rightText);
            });
        });
    }

    private String panelText(DeskRow row) {
        try {
            if (row.study != null) return row.study.quote + "\n\n" + row.study.body;
            SearchResult result = row.result;
            if (result.bible != null) return BibleSearchRepository.indexedChapter(this, result.bible);
            if (result.isPrayer()) return PrayerRepository.read(this, result.prayer);
            if (result.isRitual()) {
                return RitualRepository.readSection(this, result.ritualDocument, result.ritualIndex);
            }
            if (result.isHours()) {
                String path = result.directFilePath;
                if (path.isEmpty()) {
                    path = EpubUtils.tableOfContents(this, result.hoursVolume)
                            .get(result.hoursIndex).filePath;
                }
                return android.text.Html.fromHtml(EpubEntryReader.read(this, result.hoursVolume, path))
                        .toString().trim();
            }
            if (result.document != null) return ContentRepository.pages(this, result.document)[result.pageIndex];
        } catch (Exception ignored) {
            // The search excerpt remains available if the full page cannot be read.
        }
        return row.snippet;
    }

    private void showPanels(DeskRow left, String leftText, DeskRow right, String rightText) {
        android.widget.LinearLayout container = new android.widget.LinearLayout(this);
        NativeUi.readerPage(container);
        boolean wide = getResources().getConfiguration().screenWidthDp >= 600
                && getResources().getConfiguration().fontScale <= 1.3;
        container.setOrientation(wide ? android.widget.LinearLayout.HORIZONTAL
                : android.widget.LinearLayout.VERTICAL);
        container.addView(panel(left, leftText), panelLayout(wide));
        container.addView(panel(right, rightText), panelLayout(wide));
        new AlertDialog.Builder(this).setTitle("Lectura en paralelo").setView(container)
                .setPositiveButton("Cerrar", null).show();
    }

    private android.widget.LinearLayout.LayoutParams panelLayout(boolean wide) {
        int height = (int) (getResources().getDisplayMetrics().heightPixels * (wide ? 0.62 : 0.30));
        return new android.widget.LinearLayout.LayoutParams(wide ? 0 : -1, height, wide ? 1 : 0);
    }

    private android.widget.LinearLayout panel(DeskRow row, String detail) {
        android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        int padding = NativeUi.dp(this, 12);
        panel.setPadding(padding, padding, padding, padding);
        android.widget.Button title = new android.widget.Button(this);
        title.setText(row.title);
        title.setMaxLines(2);
        title.setAllCaps(false);
        title.setOnClickListener(v -> open(row));
        panel.addView(title, new android.widget.LinearLayout.LayoutParams(-1, -2));
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        TextView text = new TextView(this);
        NativeUi.readerBody(this, text);
        text.setText(detail);
        scroll.addView(text);
        panel.addView(scroll, new android.widget.LinearLayout.LayoutParams(-1, 0, 1));
        return panel;
    }

    private void chooseExport() {
        new AlertDialog.Builder(this).setTitle("Exportar Mi estudio")
                .setItems(new String[]{
                                "Markdown (.md)",
                                "JSON portable (.json)",
                                "Obsidian (.md)"
                        },
                        (dialog, which) -> launchExport(which))
                .setNegativeButton("Cancelar", null).show();
    }

    private void launchExport(int format) {
        exportFormat = format;
        boolean json = format == EXPORT_JSON;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(json ? "application/json" : "text/markdown");
        String name = json ? "ministerium-mi-estudio.json"
                : format == EXPORT_OBSIDIAN ? "ministerium-mi-estudio-obsidian.md"
                : "ministerium-mi-estudio.md";
        intent.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(intent, EXPORT_STUDY);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != EXPORT_STUDY || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        try {
            byte[] bytes = exportFormat == EXPORT_JSON ? StudyExport.json(this)
                    : exportFormat == EXPORT_OBSIDIAN ? StudyExport.obsidian(this)
                    : StudyExport.markdown(this);
            try (OutputStream output = getContentResolver().openOutputStream(data.getData(), "w")) {
                if (output == null) throw new IllegalStateException("No se pudo abrir el destino.");
                output.write(bytes);
                output.flush();
            }
            Toast.makeText(this, "Mi estudio se exportó correctamente.", Toast.LENGTH_LONG).show();
        } catch (Exception error) {
            Toast.makeText(this, "No se pudo exportar Mi estudio.", Toast.LENGTH_LONG).show();
        }
    }

    private static String source(SearchResult result) {
        if (result.bible != null) return "Biblia";
        if (result.isPrayer()) return "Oraciones";
        if (result.isRitual()) return "Rituales · " + result.ritualDocument.title;
        if (result.isLiturgicalDate()) return "Calendario";
        if (result.isHours()) {
            if ("catechism".equals(result.hoursVolume.id)) return "Catecismo";
            if (HoursRepository.isReference(result.hoursVolume)) return "Magisterio";
            return HoursRepository.isDevotional(result.hoursVolume)
                    ? "Devocionario" : "Liturgia";
        }
        return result.document == null ? "Biblioteca" : result.document.title;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ").trim();
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private static final class DeskRow {
        final String source, reason, title, snippet;
        final SearchResult result;
        final StudyEntry study;
        DeskRow(String source, String reason, String title, String snippet,
                SearchResult result, StudyEntry study) {
            this.source = source; this.reason = reason; this.title = title;
            this.snippet = snippet; this.result = result; this.study = study;
        }
    }
}
