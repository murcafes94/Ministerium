package com.fabri.ministerium;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class CanonCommentaryActivity extends ThemedActivity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<?> request;
    private int generation;

    @Override protected void onCreate(Bundle state) {
        ThemeUtils.apply(this);
        super.onCreate(state);
        int canon = getIntent().getIntExtra(CanonLawActivity.EXTRA_CANON, 0);
        if (canon > 0) showComment(canon);
        else showSearch(state);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(16 * getResources().getDisplayMetrics().density);
        view.setPadding(padding, padding, padding, padding);
        view.setBackgroundColor(getResources().getColor(R.color.cream));
        return view;
    }

    private EditText searchInput;

    private void showSearch(Bundle state) {
        LinearLayout root = column();
        root.addView(NativeUi.header(this, "Comentarios del Código", false));
        searchInput = new EditText(this);
        searchInput.setHint("Canon, materia o palabras del comentario");
        searchInput.setSingleLine();
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        root.addView(searchInput);
        Button search = new Button(this);
        search.setText("Buscar sin conexión");
        root.addView(search);
        TextView status = new TextView(this);
        root.addView(status);
        ListView results = new ListView(this);
        root.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        Runnable run = () -> search(searchInput.getText().toString(), status, results);
        search.setOnClickListener(v -> run.run());
        searchInput.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            run.run();
            return true;
        });
        if (state != null) searchInput.setText(state.getString("query", ""));
        run.run();
    }

    private void search(String query, TextView status, ListView list) {
        if (request != null) request.cancel(true);
        int searchGeneration = ++generation;
        status.setText("Buscando en los comentarios locales…");
        list.setAdapter(null);
        request = worker.submit(() -> {
            try {
                List<CanonCommentaryRepository.Entry> entries =
                        CanonCommentaryRepository.search(getApplicationContext(), query, 200);
                List<Map<String, String>> rows = new ArrayList<>();
                for (CanonCommentaryRepository.Entry entry : entries) {
                    rows.add(Rows.row("Comentario · " + entry.commentedCanons, "Edición de estudio de 2001"));
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || generation != searchGeneration) return;
                    status.setText(entries.isEmpty() ? "Sin comentarios para esta búsqueda"
                            : entries.size() + (entries.size() == 200 ? " resultados mostrados · afina la búsqueda"
                            : " comentarios encontrados"));
                    list.setAdapter(Rows.adapter(this, rows));
                    list.setOnItemClickListener((parent, view, position, id) ->
                            startActivity(new Intent(this, CanonCommentaryActivity.class)
                                    .putExtra(CanonLawActivity.EXTRA_CANON, entries.get(position).canon)));
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && generation == searchGeneration)
                        status.setText("No se pudo consultar la edición local.");
                });
            }
        });
    }

    private void showComment(int canon) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = column();
        NativeUi.addCenteredRoot(scroll, root, 820);
        root.addView(NativeUi.header(this, "Comentario al canon " + canon, true));
        Button law = new Button(this);
        law.setText("Ver el canon vigente");
        law.setOnClickListener(v -> startActivity(new Intent(this, CanonLawActivity.class)
                .putExtra(CanonLawActivity.EXTRA_CANON, canon)));
        root.addView(law);
        TextView content = new TextView(this);
        NativeUi.readerBody(this, content);
        content.setText("Abriendo comentario local…");
        root.addView(content);
        setContentView(scroll);
        worker.submit(() -> {
            String text;
            try {
                CanonCommentaryRepository.Entry entry = CanonCommentaryRepository.find(getApplicationContext(), canon);
                if (entry == null) {
                    text = "Esta edición carece de comentario para el canon " + canon + ".";
                } else {
                    String article = CanonCommentaryRepository.article(getApplicationContext(), entry);
                    text = CanonCommentaryRepository.plainText(article);
                    if (text.isEmpty()) throw new java.io.IOException("Comentario vacío");
                    if (CanonTextRepository.find(getApplicationContext(), canon) != null) {
                        text = "Edición histórica de 2001. Este canon fue reformado. Consulta el texto vigente.\n\n" + text;
                    }
                }
            } catch (Exception error) {
                text = "No se pudo abrir el comentario.";
            }
            String result = text;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) content.setText(result);
            });
        });
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (searchInput != null) state.putString("query", searchInput.getText().toString());
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
