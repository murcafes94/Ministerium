package com.fabri.ministerium;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.ActionMode;
import android.view.GestureDetector;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.UUID;

/** Contrato compartido para lectores basados en TextView. */
public final class TextViewReaderChrome {
    private static final int HIGHLIGHT = 9401, NOTE = 9402, MEDITATION = 9403,
            DICTIONARY = 9404, TRANSLATE = 9405, READ = 9406, REFERENCE = 9407, LECTIO = 9408;

    private TextViewReaderChrome() {}

    public static void attach(Activity activity, TextView content, ScrollView scroll,
                              View header, ReaderContext context,
                              ReaderChrome.Navigator navigator) {
        applyPreferences(activity, content);
        attachStudy(activity, content, context, StudyStore.forSource(activity, context.sourceKey),
                gestures(activity, content, navigator));
        if (header != null) {
            header.animate().cancel();
            header.setVisibility(View.VISIBLE);
            header.setAlpha(1f);
            header.setTranslationY(0f);
        }
        if (scroll != null) scroll.setOnScrollChangeListener(null);
    }

    public static void bindMore(Activity activity, View button, TextView content,
                                ReaderContext context) {
        if (button == null) return;
        button.setOnClickListener(v -> new AlertDialog.Builder(activity)
                .setTitle(context.title)
                .setItems(new String[]{"Leer en voz alta", "Mesa de estudio", "Compartir"},
                        (dialog, which) -> {
                            if (which == 0) ReaderTtsController.speakSelection(activity,
                                    content.getText().toString());
                            else if (which == 1) activity.startActivity(new Intent(activity,
                                    StudyDeskActivity.class).putExtra(
                                    StudyDeskActivity.EXTRA_QUERY, context.reference));
                            else activity.startActivity(Intent.createChooser(
                                    new Intent(Intent.ACTION_SEND).setType("text/plain")
                                            .putExtra(Intent.EXTRA_TEXT, context.title + "\n"
                                                    + context.reference), "Compartir"));
                        }).show());
    }

    private static void applyPreferences(Activity activity, TextView content) {
        content.setTextSize(17f * ReaderPreferences.textZoom(activity) / 110f);
        String family = ReaderPreferences.family(activity);
        if (ReaderPreferences.PALATINO.equals(family)) family = ReaderPreferences.SERIF;
        content.setTypeface(Typeface.create(family,
                ReaderPreferences.weight(activity) >= 600
                        ? Typeface.BOLD : Typeface.NORMAL));
        content.setLineSpacing(0, ReaderPreferences.lineHeight(activity));
    }

    private static View.OnTouchListener gestures(Activity activity, TextView content,
                                       ReaderChrome.Navigator navigator) {
        final float[] accumulated = {1f};
        ScaleGestureDetector scale = new ScaleGestureDetector(activity,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(ScaleGestureDetector detector) {
                        accumulated[0] *= detector.getScaleFactor();
                        if (accumulated[0] > 1.12f || accumulated[0] < .89f) {
                            ReaderPreferences.changeTextZoom(activity,
                                    accumulated[0] > 1f ? 5 : -5);
                            applyPreferences(activity, content);
                            accumulated[0] = 1f;
                        }
                        return true;
                    }
                });
        GestureDetector gesture = new GestureDetector(activity,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override public boolean onDown(MotionEvent event) { return true; }
                    @Override public boolean onFling(MotionEvent first, MotionEvent last,
                                                     float vx, float vy) {
                        if (first == null || last == null || navigator == null) return false;
                        float dx = last.getX() - first.getX();
                        float dy = last.getY() - first.getY();
                        if (Math.abs(dx) < 120 || Math.abs(dx) < Math.abs(dy) * 1.7f) return false;
                        if (dx < 0 && navigator.canNext()) navigator.next();
                        else if (dx > 0 && navigator.canPrevious()) navigator.previous();
                        else return false;
                        return true;
                    }
                });
        return (view, event) -> {
            scale.onTouchEvent(event);
            if (!scale.isInProgress()) gesture.onTouchEvent(event);
            return scale.isInProgress();
        };
    }

    static void attachStudy(Activity activity, TextView content, ReaderContext context) {
        attachStudy(activity, content, context, StudyStore.forSource(activity, context.sourceKey));
    }

    static void attachStudy(Activity activity, TextView content, ReaderContext context,
                            java.util.List<StudyEntry> annotations) {
        attachStudy(activity, content, context, annotations, null);
    }

    private static void attachStudy(Activity activity, TextView content, ReaderContext context,
                                    java.util.List<StudyEntry> annotations,
                                    View.OnTouchListener gestures) {
        GestureDetector taps = new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent event) {
                if (content.hasSelection() || content.getLayout() == null) return false;
                int offset = content.getOffsetForPosition(event.getX(), event.getY());
                android.text.Layout layout = content.getLayout();
                float x = event.getX() - content.getTotalPaddingLeft() + content.getScrollX();
                float y = event.getY() - content.getTotalPaddingTop() + content.getScrollY();
                int line = layout.getLineForVertical((int) y);
                if (y < 0 || y >= layout.getHeight()
                        || x < layout.getLineLeft(line) || x >= layout.getLineRight(line)) return false;
                java.util.List<String> ids = highlightIdsAt(content.getText(), offset);
                if (ids.isEmpty()) return false;
                showHighlights(activity, content, context, ids);
                return true;
            }
        });
        content.setOnTouchListener((view, event) -> {
            boolean handled = taps.onTouchEvent(event);
            boolean navigating = gestures != null && gestures.onTouch(view, event);
            return navigating || (event.getActionMasked() == MotionEvent.ACTION_UP && handled);
        });
        for (StudyEntry entry : annotations) {
            if (StudyEntry.HIGHLIGHT.equals(entry.type)) applyHighlight(content, entry);
        }
        content.setTextIsSelectable(true);
        content.setHighlightColor(Color.parseColor(ThemeUtils.isDark(activity) ? "#6B5728" : "#E2C66F"));
        content.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
            @Override public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                // Some OEM selection toolbars omit sharing. Reuse platform IDs to avoid
                // duplicate actions when Android has already supplied copy/share.
                addAction(menu, android.R.id.copy, 80, "Copiar",
                        android.R.drawable.ic_menu_edit, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, android.R.id.shareText, 81, "Compartir",
                        android.R.drawable.ic_menu_share, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, HIGHLIGHT, 90, "Subrayar",
                        android.R.drawable.ic_menu_edit, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, NOTE, 91, "Nota",
                        android.R.drawable.ic_menu_save, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, DICTIONARY, 92, "Diccionario",
                        android.R.drawable.ic_menu_search, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, MEDITATION, 93, "Reflexión",
                        android.R.drawable.ic_menu_info_details, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, TRANSLATE, 94, "Traducir",
                        android.R.drawable.ic_menu_set_as, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                if (context.allowTts) addAction(menu, READ, 95, "Leer",
                        android.R.drawable.ic_lock_silent_mode_off, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                addAction(menu, REFERENCE, 96, "Buscar referencia",
                        android.R.drawable.ic_menu_search, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                if ("Biblia".equals(context.category) && context.sourceKey.matches("bible:[a-z0-9-]+:[A-Za-z0-9]+:[0-9]+:[0-9]+"))
                    addAction(menu, LECTIO, 97, "Lectio divina", android.R.drawable.ic_menu_edit, MenuItem.SHOW_AS_ACTION_IF_ROOM);
                return true;
            }

            @Override public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                return false;
            }

            @Override public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                int id = item.getItemId();
                if (id != android.R.id.copy && id != android.R.id.shareText
                        && (id < HIGHLIGHT || id > LECTIO)) return false;
                int start = Math.max(0, content.getSelectionStart());
                int end = Math.max(start, content.getSelectionEnd());
                if (end <= start) return true;
                String selected = content.getText().subSequence(start, end).toString().trim();
                if (selected.isEmpty()) return true;
                if (id == android.R.id.copy) {
                    android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                            activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) clipboard.setPrimaryClip(
                            android.content.ClipData.newPlainText(context.title, selected));
                } else if (id == android.R.id.shareText) {
                    activity.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, selected), "Compartir"));
                } else if (id == HIGHLIGHT) chooseHighlight(activity, content, context, start, end);
                else if (id == NOTE || id == MEDITATION) {
                    activity.startActivity(new Intent(activity, StudyEditorActivity.class)
                            .putExtra(StudyEditorActivity.EXTRA_TYPE,
                                    id == NOTE ? StudyEntry.NOTE : StudyEntry.MEDITATION)
                            .putExtra(StudyEditorActivity.EXTRA_CATEGORY, context.category)
                            .putExtra(StudyEditorActivity.EXTRA_SOURCE, context.source)
                            .putExtra(StudyEditorActivity.EXTRA_SOURCE_KEY, context.sourceKey)
                            .putExtra(StudyEditorActivity.EXTRA_REFERENCE, context.reference)
                            .putExtra(StudyEditorActivity.EXTRA_QUOTE, selected));
                } else if (id == DICTIONARY) {
                    DictionarySelectionHelper.showDictionary(activity, selected);
                } else if (id == TRANSLATE) {
                    DictionarySelectionHelper.showTranslator(activity, selected);
                } else if (id == LECTIO) {
                    activity.startActivity(LectioActivity.free(activity, context.reference, context.source, context.sourceKey, selected));
                } else if (id == REFERENCE) {
                    UniversalSelectionMenu.showReferenceSearch(activity, selected);
                } else {
                    ReaderTtsController.speakSelection(activity, selected);
                }
                mode.finish();
                return true;
            }

            @Override public void onDestroyActionMode(ActionMode mode) {}
        });
    }

    private static void addAction(Menu menu, int id, int order, String title,
                                  int icon, int showAsAction) {
        MenuItem item = menu.findItem(id);
        if (item == null) item = menu.add(Menu.NONE, id, order, title);
        item.setIcon(icon);
        item.setShowAsAction(showAsAction);
    }

    private static void chooseHighlight(Activity activity, TextView content,
                                        ReaderContext context, int start, int end) {
        String selected = content.getText().subSequence(start, end).toString();

        new AlertDialog.Builder(activity).setTitle("Color del subrayado")
                .setItems(COLOR_NAMES, (dialog, which) -> {
                    StudyEntry entry = new StudyEntry();
                    entry.id = UUID.randomUUID().toString();
                    entry.type = StudyEntry.HIGHLIGHT;
                    entry.category = context.category;
                    entry.source = context.source;
                    entry.sourceKey = context.sourceKey;
                    entry.reference = context.reference;
                    entry.title = context.title;
                    entry.contentId = context.contentId;
                    entry.quote = selected;
                    entry.anchorText = selected;
                    entry.semanticUnitId = context.sourceKey;
                    entry.startOffset = start;
                    entry.endOffset = end;
                    entry.color = COLOR_KEYS[which];
                    if (!StudyStore.save(activity, entry)) {
                        Toast.makeText(activity, "No se pudo guardar el subrayado.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    applyHighlight(content, entry);
                    Toast.makeText(activity, "Subrayado guardado en Mi estudio.",
                            Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancelar", null).show();
    }

    static void applyHighlight(TextView content, StudyEntry entry) {
        SpannableString text = new SpannableString(content.getText());
        String quote = entry.anchorText.isEmpty() ? entry.quote : entry.anchorText;
        if (quote.isEmpty()) return;
        int start = entry.startOffset;
        if (start < 0 || start + quote.length() > text.length()
                || !text.toString().startsWith(quote, start)) {
            start = text.toString().indexOf(quote);
        }
        if (start < 0) return;
        int end = start + quote.length();
        if (!entry.id.isEmpty()) clearHighlight(text, entry.id);
        text.setSpan(new HighlightBackground(entry.id, color(entry.color)), start, end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new HighlightForeground(entry.id), start, end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        content.setText(text);
    }

    private static final String[] COLOR_NAMES = {"Amarillo", "Verde", "Azul", "Rojo", "Gris"};
    private static final String[] COLOR_KEYS = {"yellow", "green", "blue", "red", "gray"};

    private static final class HighlightBackground extends BackgroundColorSpan {
        final String id;
        HighlightBackground(String id, int color) { super(color); this.id = id; }
    }

    private static final class HighlightForeground extends ForegroundColorSpan {
        final String id;
        HighlightForeground(String id) { super(Color.rgb(35, 31, 27)); this.id = id; }
    }

    static java.util.List<String> highlightIdsAt(CharSequence text, int offset) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        if (!(text instanceof android.text.Spanned) || offset < 0 || offset >= text.length()) return ids;
        android.text.Spanned spans = (android.text.Spanned) text;
        for (HighlightBackground span : spans.getSpans(offset, offset + 1, HighlightBackground.class)) {
            ids.add(span.id);
        }
        return ids;
    }

    private static void clearHighlight(Spannable text, String id) {
        for (HighlightBackground span : text.getSpans(0, text.length(), HighlightBackground.class)) {
            if (id.equals(span.id)) text.removeSpan(span);
        }
        for (HighlightForeground span : text.getSpans(0, text.length(), HighlightForeground.class)) {
            if (id.equals(span.id)) text.removeSpan(span);
        }
    }

    static StudyEntry deleteHighlight(Activity activity, TextView content, String id) {
        StudyEntry deleted = StudyStore.delete(activity, id);
        if (deleted != null) {
            SpannableString text = new SpannableString(content.getText());
            clearHighlight(text, id);
            content.setText(text);
        }
        return deleted;
    }

    static boolean saveHighlight(Activity activity, TextView content, StudyEntry entry) {
        if (!StudyStore.save(activity, entry)) return false;
        applyHighlight(content, entry);
        return true;
    }

    private static void showHighlights(Activity activity, TextView content, ReaderContext context,
                                       java.util.List<String> ids) {
        java.util.List<StudyEntry> entries = new java.util.ArrayList<>();
        for (StudyEntry entry : StudyStore.forSource(activity, context.sourceKey)) {
            if (ids.contains(entry.id) && StudyEntry.HIGHLIGHT.equals(entry.type)) entries.add(entry);
        }
        if (entries.size() == 1) showHighlight(activity, content, entries.get(0));
        else if (!entries.isEmpty()) {
            String[] labels = new String[entries.size()];
            for (int i = 0; i < labels.length; i++) {
                StudyEntry entry = entries.get(i);
                String quote = entry.quote.replaceAll("\\s+", " ").trim();
                labels[i] = (i + 1) + ". " + (quote.length() > 100 ? quote.substring(0, 100) + "…" : quote);
            }
            new AlertDialog.Builder(activity).setTitle("Elegir subrayado")
                    .setItems(labels, (dialog, which) -> showHighlight(activity, content, entries.get(which)))
                    .setNegativeButton("Cancelar", null).show();
        }
    }

    private static void showHighlight(Activity activity, TextView content, StudyEntry entry) {
        new AlertDialog.Builder(activity).setTitle("Subrayado")
                .setItems(new String[]{"Cambiar color", entry.body.isEmpty() ? "Añadir nota" : "Editar nota",
                                "Copiar fragmento", "Eliminar subrayado"}, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            new AlertDialog.Builder(activity).setTitle("Color del subrayado")
                                    .setItems(COLOR_NAMES, (colors, index) -> {
                                        entry.color = COLOR_KEYS[index];
                                        if (!saveHighlight(activity, content, entry)) showSaveError(activity);
                                    }).setNegativeButton("Cancelar", null).show();
                            break;
                        case 1:
                            android.widget.EditText input = new android.widget.EditText(activity);
                            input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                                    | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                            input.setText(entry.body);
                            new AlertDialog.Builder(activity).setTitle("Nota del subrayado").setView(input)
                                    .setPositiveButton("Guardar", (editor, action) -> {
                                        entry.body = input.getText().toString();
                                        if (!saveHighlight(activity, content, entry)) showSaveError(activity);
                                    }).setNegativeButton("Cancelar", null).show();
                            break;
                        case 2:
                            android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                                    activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                            if (clipboard != null) clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("Subrayado", entry.quote));
                            break;
                        case 3:
                            StudyEntry deleted = deleteHighlight(activity, content, entry.id);
                            if (deleted == null) showSaveError(activity);
                            else new AlertDialog.Builder(activity).setMessage("Subrayado eliminado.")
                                    .setPositiveButton("Deshacer", (undo, action) -> {
                                        if (!saveHighlight(activity, content, deleted)) showSaveError(activity);
                                    }).setNegativeButton("Cerrar", null).show();
                            break;
                        default:
                            break;
                    }
                }).setNegativeButton("Cancelar", null).show();
    }

    private static void showSaveError(Activity activity) {
        Toast.makeText(activity, "No se pudo guardar el cambio.", Toast.LENGTH_SHORT).show();
    }

    private static int color(String key) {
        if ("green".equals(key)) return Color.rgb(168, 213, 162);
        if ("blue".equals(key)) return Color.rgb(169, 199, 232);
        if ("red".equals(key)) return Color.rgb(233, 170, 167);
        if ("gray".equals(key)) return Color.rgb(199, 199, 199);
        return Color.rgb(244, 215, 122);
    }
}
