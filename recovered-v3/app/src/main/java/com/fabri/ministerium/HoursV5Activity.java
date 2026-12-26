package com.fabri.ministerium;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;
import org.json.JSONArray;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Native Ministerium 5 hub for Liturgia de las Horas. */
public class HoursV5Activity extends ThemedActivity {
    public static final String EXTRA_YEAR = "v5_hours_year";
    public static final String EXTRA_MONTH = "v5_hours_month";
    public static final String EXTRA_DAY = "v5_hours_day";
    private static final String STATE_SELECTED_DATE = "v5_hours_selected_date";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Map<String, HourEntry> hours = new HashMap<>();
    private final Map<String, HourEntry> temporalHours = new HashMap<>();
    private int requestGeneration;
    private String restoredOptionId = "";
    private Calendar selectedDate;
    private LiturgicalDay currentDay;
    private HoursOfficeSelection officeSelection;
    private HoursOfficeOption selectedOffice;
    private List<CommonOfficeChoice> commonChoices = Collections.emptyList();
    private CommonOfficeChoice selectedCommon;
    private TextView dateView;
    private TextView celebrationView;
    private TextView detailsView;
    private TextView sourceView;
    private TextView sourceChoice;
    private JSONObject dailyDay;
    private JSONObject dailyOption;
    private boolean preferLibrary;
    private TextView officeChoice;
    private TextView commonChoice;
    private LinearLayout hourList;
    private ProgressBar progress;

    @Override protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.apply(this);
        super.onCreate(savedInstanceState);
        preferLibrary = getSharedPreferences("hours_source_v5", MODE_PRIVATE).getBoolean("library", false);
        selectedDate = selectedDate();
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_SELECTED_DATE)) {
            selectedDate.setTimeInMillis(savedInstanceState.getLong(STATE_SELECTED_DATE));
            restoredOptionId = savedInstanceState.getString("daily-option", "");
        }
        setContentView(buildScreen());
        loadDate();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        if (selectedDate != null) outState.putLong(STATE_SELECTED_DATE, selectedDate.getTimeInMillis());
        if (dailyOption != null) outState.putString("daily-option", dailyOption.optString("id"));
        super.onSaveInstanceState(outState);
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private View buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.cream));
        LinearLayout root = column();
        root.setPadding(dp(16), dp(18), dp(16), dp(30));
        NativeUi.addCenteredRoot(scroll, root, 900);
        root.addView(NativeUi.header(this, "Liturgia de las Horas", false));
        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView previous = action("‹");
        NativeUi.dateControl(previous, "Día anterior");
        previous.setOnClickListener(v -> moveDay(-1));
        dateRow.addView(previous, new LinearLayout.LayoutParams(dp(48), dp(52)));
        dateView = text("", 18, R.color.ink, true);
        dateView.setGravity(Gravity.CENTER);
        NativeUi.dateControl(dateView, "Elegir fecha");
        dateView.setOnClickListener(v -> chooseDate());
        dateRow.addView(dateView, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView next = action("›");
        NativeUi.dateControl(next, "Día siguiente");
        next.setOnClickListener(v -> moveDay(1));
        dateRow.addView(next, new LinearLayout.LayoutParams(dp(48), dp(52)));
        root.addView(dateRow);
        TextView today = text("Hoy", 15, R.color.wine, true);
        NativeUi.dateControl(today, "Volver al oficio de hoy");
        today.setGravity(Gravity.CENTER);
        today.setOnClickListener(v -> {
            selectedDate = Calendar.getInstance();
            loadDate();
        });
        root.addView(today, new LinearLayout.LayoutParams(-1, -2));
        celebrationView = text("", 25, R.color.wine, true);
        celebrationView.setPadding(0, dp(16), 0, dp(5));
        root.addView(celebrationView);
        detailsView = text("", 14, R.color.muted, false);
        root.addView(detailsView);
        sourceView = text("", 12, R.color.muted, false);
        sourceView.setPadding(0, dp(4), 0, dp(10));
        root.addView(sourceView);
        sourceChoice = text("Fuente de los oficios", 15, R.color.wine, true);
        NativeUi.dateControl(sourceChoice, "Elegir fuente de los oficios");
        sourceChoice.setGravity(Gravity.CENTER);
        sourceChoice.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Fuente de los oficios")
                .setSingleChoiceItems(new String[]{"Repositorio diario · sin conexión", "Solo biblioteca local · calendario de Ecuador"}, preferLibrary ? 1 : 0,
                    (dialog, which) -> { preferLibrary = which == 1; getSharedPreferences("hours_source_v5", MODE_PRIVATE).edit().putBoolean("library", preferLibrary).apply(); dialog.dismiss(); loadDate(); })
                .setNegativeButton("Cancelar", null).show());
        root.addView(sourceChoice);
        officeChoice = text("Elegir oficio", 15, R.color.wine, true);
        officeChoice.setMinHeight(dp(52));
        officeChoice.setGravity(Gravity.CENTER);
        officeChoice.setPadding(dp(12), dp(12), dp(12), dp(12));
        officeChoice.setBackgroundResource(R.drawable.bg_button_secondary);
        officeChoice.setOnClickListener(v -> chooseOffice());
        LinearLayout.LayoutParams choiceLp = new LinearLayout.LayoutParams(-1, -2);
        choiceLp.setMargins(0, 0, 0, dp(8));
        root.addView(officeChoice, choiceLp);
        commonChoice = text("Común: no necesario", 14, R.color.wine, true);
        commonChoice.setMinHeight(dp(52));
        commonChoice.setGravity(Gravity.CENTER);
        commonChoice.setPadding(dp(12), dp(11), dp(12), dp(11));
        commonChoice.setBackgroundResource(R.drawable.bg_button_secondary);
        commonChoice.setOnClickListener(v -> chooseCommon());
        LinearLayout.LayoutParams commonLp = new LinearLayout.LayoutParams(-1, -2);
        commonLp.setMargins(0, 0, 0, dp(14));
        root.addView(commonChoice, commonLp);
        progress = new ProgressBar(this);
        LinearLayout.LayoutParams progressLp = new LinearLayout.LayoutParams(dp(32), dp(32));
        progressLp.gravity = Gravity.CENTER_HORIZONTAL;
        progressLp.setMargins(0, dp(8), 0, dp(14));
        root.addView(progress, progressLp);
        hourList = column();
        root.addView(hourList);
        TextView readings = text("Lecturas de la Misa", 16, R.color.wine, true);
        readings.setGravity(Gravity.CENTER);
        readings.setPadding(dp(14), dp(14), dp(14), dp(14));
        readings.setBackgroundResource(R.drawable.bg_button_secondary);
        readings.setOnClickListener(v -> openMassWord());
        LinearLayout.LayoutParams readingsLp = new LinearLayout.LayoutParams(-1, -2);
        readingsLp.setMargins(0, dp(8), 0, 0);
        root.addView(readings, readingsLp);
        return scroll;
    }

    private void loadDate() {
        getSharedPreferences("hours_navigation", MODE_PRIVATE).edit().putString("last_date", key(selectedDate)).apply();
        final int generation = ++requestGeneration;
        final Calendar request = (Calendar) selectedDate.clone();
        final String requestKey = key(request);
        renderDate();
        final boolean useDaily = !preferLibrary;
        dailyDay = null;
        dailyOption = null;
        sourceChoice.setText(preferLibrary ? "Fuente: solo biblioteca local · cambiar"
                : "Fuente: biblioteca local · cambiar");
        officeChoice.setVisibility(View.VISIBLE);
        commonChoice.setVisibility(View.VISIBLE);
        progress.setVisibility(View.VISIBLE);
        hourList.removeAllViews();
        officeChoice.setEnabled(false);
        officeChoice.setAlpha(.55f);
        commonChoice.setEnabled(false);
        commonChoice.setAlpha(.55f);
        executor.submit(() -> {
            try {
                JSONObject published = useDaily ? HoursDailyRepository.day(getApplicationContext(), request) : null;
                JSONArray options = published == null ? null : published.optJSONArray("options");
                if (options != null && options.optJSONObject(0) != null) {
                    runOnUiThread(() -> {
                        if (generation != requestGeneration || isFinishing() || isDestroyed()) return;
                        dailyDay = published;
                        dailyOption = options.optJSONObject(0);
                        for (int i = 0; i < options.length(); i++) {
                            JSONObject option = options.optJSONObject(i);
                            if (option != null && restoredOptionId.equals(option.optString("id"))) dailyOption = option;
                        }
                        restoredOptionId = "";
                        renderDailyDay();
                    });
                    return;
                }
                LiturgicalDay day = LiturgicalResolver.resolve(getApplicationContext(), request);
                HoursOfficeSelection resolved = HoursV5OfficePolicy.resolve(day);
                HoursOfficeOption chosen = resolved.getDefaultOption();
                List<HourEntry> temporalEntries = day.temporalOffice == null ? Collections.emptyList() : DailyHoursRepository.hoursFor(getApplicationContext(), day.temporalOffice, request);
                List<HourEntry> entries;
                if (chosen == null) entries = Collections.emptyList();
                else if (chosen.getSource() == HoursOfficeSource.TEMPORAL) entries = temporalEntries;
                else entries = DailyHoursRepository.hoursFor(getApplicationContext(), chosen.getOffice(), request);
                List<CommonOfficeChoice> commons = commonChoicesFor(chosen);
                CommonOfficeChoice initialCommon = commons.size() == 1 ? commons.get(0) : null;
                runOnUiThread(() -> {
                    if (generation != requestGeneration || !requestKey.equals(key(selectedDate)) || isFinishing()) return;
                    currentDay = day; officeSelection = resolved; selectedOffice = chosen; commonChoices = commons; selectedCommon = initialCommon;
                    applyTemporalEntries(temporalEntries); applyEntries(entries); renderResolvedDay();
                });
            } catch (Exception error) { runOnUiThread(() -> showResolveError(requestKey, generation)); }
        });
    }

    private void loadSelectedOffice(HoursOfficeOption option) {
        if (option == null || currentDay == null) return;
        final int generation = ++requestGeneration;
        final String requestKey = key(selectedDate);
        final Calendar request = (Calendar) selectedDate.clone();
        progress.setVisibility(View.VISIBLE); hourList.removeAllViews(); commonChoice.setEnabled(false); commonChoice.setAlpha(.55f);
        executor.submit(() -> {
            try {
                List<HourEntry> entries = option.getSource() == HoursOfficeSource.TEMPORAL && !temporalHours.isEmpty() ? new java.util.ArrayList<>(temporalHours.values()) : DailyHoursRepository.hoursFor(getApplicationContext(), option.getOffice(), request);
                List<CommonOfficeChoice> commons = commonChoicesFor(option);
                CommonOfficeChoice initialCommon = commons.size() == 1 ? commons.get(0) : null;
                runOnUiThread(() -> {
                    if (generation != requestGeneration || !requestKey.equals(key(selectedDate)) || isFinishing()) return;
                    selectedOffice = option; commonChoices = commons; selectedCommon = initialCommon; applyEntries(entries); renderResolvedDay();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (generation != requestGeneration || !requestKey.equals(key(selectedDate)) || isFinishing()) return;
                    selectedOffice = option; commonChoices = Collections.emptyList(); selectedCommon = null; hours.clear(); progress.setVisibility(View.GONE);
                    sourceView.setText("El formulario elegido no tiene contenido local verificable. No se sustituirá con otro oficio.");
                    renderHours(); updateOfficeChooser(); updateCommonChooser();
                });
            }
        });
    }

    private List<CommonOfficeChoice> commonChoicesFor(HoursOfficeOption option) {
        if (option == null || option.getSource() != HoursOfficeSource.PROPER) return Collections.emptyList();
        try { return HoursV5CommonPolicy.filter(option.getOffice(), SaintOfficeRepository.commonChoices(getApplicationContext(), option.getOffice())); }
        catch (Exception ignored) { return Collections.emptyList(); }
    }
    private void applyEntries(List<HourEntry> entries) { hours.clear(); for (HourEntry entry : entries) hours.put(entry.key, entry); }
    private void applyTemporalEntries(List<HourEntry> entries) { temporalHours.clear(); for (HourEntry entry : entries) temporalHours.put(entry.key, entry); }
    private void showResolveError(String requestKey, int generation) {
        if (generation != requestGeneration || !requestKey.equals(key(selectedDate)) || isFinishing()) return;
        currentDay = null; officeSelection = null; selectedOffice = null; commonChoices = Collections.emptyList(); selectedCommon = null; hours.clear(); temporalHours.clear();
        celebrationView.setText("Oficio del día"); detailsView.setText("No se pudo resolver el oficio para esta fecha."); sourceView.setText("Ministerium no mezclará contenido de otra celebración como sustitución."); progress.setVisibility(View.GONE);
        updateOfficeChooser(); updateCommonChooser(); renderHours();
    }
    private void renderDate() {
        String date = new SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "EC")).format(selectedDate.getTime());
        dateView.setText(date.substring(0, 1).toUpperCase(Locale.ROOT) + date.substring(1));
    }
    private void renderResolvedDay() {
        String celebration = selectedOffice == null ? currentDay.celebration : selectedOffice.getTitle();
        celebrationView.setText(celebration == null || celebration.trim().isEmpty() ? "Oficio del día" : celebration);
        StringBuilder details = new StringBuilder();
        String liturgicalColor = selectedOffice != null && selectedOffice.getOffice().liturgicalColor != null && !selectedOffice.getOffice().liturgicalColor.isEmpty() ? selectedOffice.getOffice().liturgicalColor : currentDay.liturgicalColor;
        if (liturgicalColor != null && !liturgicalColor.isEmpty()) details.append("Color ").append(liturgicalColor.toLowerCase(Locale.ROOT));
        int ordinaryWeek = LiturgicalResolver.ordinaryWeekNumber(selectedDate);
        if (ordinaryWeek > 0) { if (details.length() > 0) details.append(" · "); details.append("Semana ").append(ordinaryWeek).append(" del Tiempo Ordinario"); }
        if (currentDay.psalterWeek != null && !currentDay.psalterWeek.isEmpty()) { if (details.length() > 0) details.append(" · "); details.append("Salterio ").append(currentDay.psalterWeek); }
        detailsView.setText(details.length() == 0 ? "Liturgia de las Horas" : details.toString());
        String source = officeSelection == null ? "Fuente aislada" : officeSelection.getReason();
        if (selectedOffice != null) source += "\n" + (selectedOffice.getSource() == HoursOfficeSource.PROPER ? "Fuente activa: propio del santoral · composición por elementos al abrir cada hora" : "Fuente activa: temporal");
        if (selectedCommon != null) source += "\nComún explícito: " + selectedCommon.title;
        else if (commonChoices.size() > 1) source += "\nHay varios comunes legítimos: debes elegir uno; Ministerium no adivinará.";
        sourceView.setText(source); progress.setVisibility(View.GONE); updateOfficeChooser(); updateCommonChooser(); renderHours();
    }
    private void updateOfficeChooser() {
        int count = officeSelection == null ? 0 : officeSelection.getOptions().size(); officeChoice.setEnabled(count > 1); officeChoice.setAlpha(count > 1 ? 1f : .55f);
        if (selectedOffice == null) officeChoice.setText("Oficio no disponible"); else if (count > 1) officeChoice.setText("Oficio: " + selectedOffice.getTitle() + " · cambiar"); else officeChoice.setText("Oficio: " + selectedOffice.getTitle());
    }
    private void updateCommonChooser() {
        int count = commonChoices == null ? 0 : commonChoices.size(); boolean proper = selectedOffice != null && selectedOffice.getSource() == HoursOfficeSource.PROPER;
        if (!proper || count == 0) { commonChoice.setText("Común: no necesario o no indicado"); commonChoice.setEnabled(false); commonChoice.setAlpha(.55f); return; }
        if (selectedCommon != null) commonChoice.setText("Común: " + selectedCommon.title + (count > 1 ? " · cambiar" : "")); else commonChoice.setText("Elegir común (" + count + " opciones explícitas)");
        commonChoice.setEnabled(count > 1); commonChoice.setAlpha(count > 1 ? 1f : .75f);
    }
    private void chooseOffice() {
        if (dailyDay != null && dailyOption != null) {
            JSONArray options = dailyDay.optJSONArray("options");
            String[] labels = new String[options.length()];
            int checked = 0;
            for (int i = 0; i < labels.length; i++) { labels[i] = options.optJSONObject(i).optString("title"); if (options.optJSONObject(i).optString("id").equals(dailyOption.optString("id"))) checked = i; }
            new AlertDialog.Builder(this).setTitle("Oficios publicados para esta fecha").setSingleChoiceItems(labels, checked,
                (dialog, which) -> { dailyOption = options.optJSONObject(which); dialog.dismiss(); renderDailyDay(); }).setNegativeButton("Cancelar", null).show();
            return;
        }
        if (officeSelection == null || officeSelection.getOptions().size() <= 1) return;
        List<HoursOfficeOption> options = officeSelection.getOptions(); String[] labels = new String[options.size()]; int checked = 0;
        for (int i = 0; i < options.size(); i++) { HoursOfficeOption option = options.get(i); labels[i] = option.getTitle() + "\n" + option.getSubtitle(); if (selectedOffice != null && option.getOffice() == selectedOffice.getOffice()) checked = i; }
        new AlertDialog.Builder(this).setTitle("Elegir oficio").setSingleChoiceItems(labels, checked, (dialog, which) -> { HoursOfficeOption chosen = options.get(which); dialog.dismiss(); loadSelectedOffice(chosen); }).setNegativeButton("Cancelar", null).show();
    }
    private void chooseCommon() {
        if (commonChoices == null || commonChoices.size() <= 1) return;
        String[] labels = new String[commonChoices.size()]; int checked = -1;
        for (int i = 0; i < commonChoices.size(); i++) { labels[i] = commonChoices.get(i).title; if (selectedCommon == commonChoices.get(i)) checked = i; }
        new AlertDialog.Builder(this).setTitle("Elegir común").setSingleChoiceItems(labels, checked, (dialog, which) -> { selectedCommon = commonChoices.get(which); dialog.dismiss(); renderResolvedDay(); }).setNeutralButton("Sin común", (dialog, which) -> { selectedCommon = null; renderResolvedDay(); }).setNegativeButton("Cancelar", null).show();
    }
    private void renderDailyDay() {
        progress.setVisibility(View.GONE);
        selectedOffice = null; selectedCommon = null; hours.clear(); temporalHours.clear();
        sourceChoice.setText("Fuente: repositorio diario · cambiar");
        celebrationView.setText(dailyOption.optString("title", "Oficio del día"));
        detailsView.setText("Oficios publicados para " + dailyDay.optString("date"));
        String module = dailyDay.optString("module");
        sourceView.setText(module.isEmpty()
                ? "Liturgiadelashoras.github.io · contenido guardado sin conexión. Las celebraciones locales se consultan en el calendario de Ecuador."
                : "Módulo verificado · " + module + " · disponible sin conexión.");
        int count = dailyDay.optJSONArray("options").length();
        officeChoice.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
        officeChoice.setEnabled(count > 1); officeChoice.setAlpha(1f);
        officeChoice.setText("Elegir celebración (" + count + " opciones)");
        commonChoice.setVisibility(View.GONE);
        renderHours();
    }

    private void renderHours() {
        hourList.removeAllViews();
        if (dailyOption != null) {
            JSONObject published = dailyOption.optJSONObject("hours");
            for (HoursV5Item item : HoursV5Semantic.items()) {
                final String asset = published.optString(item.getKey());
                LinearLayout card = column(); card.setPadding(dp(18), dp(16), dp(18), dp(16)); card.setBackgroundResource(R.drawable.bg_card);
                card.addView(text(item.getTitle(), 18, asset.isEmpty() ? R.color.muted : R.color.ink, true));
                TextView sub = text(asset.isEmpty() ? "No publicado para esta celebración" : item.getSummary(), 13, R.color.muted, false); sub.setPadding(0, dp(4), 0, 0); card.addView(sub);
                card.setEnabled(!asset.isEmpty()); card.setAlpha(asset.isEmpty() ? .55f : 1f); card.setFocusable(!asset.isEmpty());
                if (!asset.isEmpty()) card.setOnClickListener(v -> {
                    Intent intent = new Intent(this, HoursV5ReaderActivity.class);
                    intent.putExtra(HoursDailyRepository.EXTRA_ASSET, asset);
                    intent.putExtra(HoursV5ReaderActivity.EXTRA_HOUR_KEY, item.getKey());
                    intent.putExtra(HoursDailyRepository.EXTRA_DATE, dailyDay.optString("date"));
                    intent.putExtra(HoursV5ReaderActivity.EXTRA_DAILY_HOURS, published.toString());
                    intent.putExtra(HoursV5ReaderActivity.EXTRA_TITLE, item.getTitle()); intent.putExtra(HoursV5ReaderActivity.EXTRA_SUBTITLE, dateView.getText().toString());
                    startActivity(intent);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, dp(9)); hourList.addView(card, lp);
            }
            return;
        }
        for (HoursV5Item item : HoursV5Semantic.items()) {
            HourEntry entry = hours.get(item.getKey()); boolean temporalFallback = false;
            if (entry == null && canUseMemorialTemporalFallback()) { entry = temporalHours.get(item.getKey()); temporalFallback = entry != null; }
            LinearLayout card = column(); card.setPadding(dp(16), dp(14), dp(16), dp(14)); card.setBackgroundResource(R.drawable.bg_button_secondary); card.addView(text(item.getTitle(), 18, entry == null ? R.color.muted : R.color.ink, true));
            String subtitle;
            if (entry == null) subtitle = "No disponible en el formulario seleccionado"; else if (temporalFallback) subtitle = "Temporal del día · " + item.getSummary(); else subtitle = entry.subtitle == null || entry.subtitle.trim().isEmpty() ? item.getSummary() : entry.subtitle;
            TextView sub = text(subtitle, 13, R.color.muted, false); sub.setPadding(0, dp(4), 0, 0); card.addView(sub); card.setEnabled(entry != null); card.setAlpha(entry == null ? .55f : 1f);
            if (entry != null) { final HourEntry openEntry = entry; final boolean openAsTemporal = temporalFallback; card.setOnClickListener(v -> openHour(openEntry, openAsTemporal)); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, dp(9)); hourList.addView(card, lp);
        }
    }
    private boolean canUseMemorialTemporalFallback() { if (selectedOffice == null || selectedOffice.getSource() != HoursOfficeSource.PROPER) return false; String rank = selectedOffice.getOffice().liturgicalRank; return "M".equals(rank) || "m".equals(rank) || "m*".equals(rank); }
    private void openHour(HourEntry entry, boolean temporalFallback) {
        if (entry == null) return;
        if ("compline".equals(entry.key)) { Intent intent = new Intent(this, HoursV5ComplineActivity.class); intent.putExtra(HoursV5ComplineActivity.EXTRA_YEAR, selectedDate.get(Calendar.YEAR)); intent.putExtra(HoursV5ComplineActivity.EXTRA_MONTH, selectedDate.get(Calendar.MONTH)); intent.putExtra(HoursV5ComplineActivity.EXTRA_DAY, selectedDate.get(Calendar.DAY_OF_MONTH)); startActivity(intent); return; }
        Intent intent = localHourIntent(entry, temporalFallback);
        if ("lauds".equals(entry.key) || "office".equals(entry.key) || "invitatory".equals(entry.key)) {
            HourEntry invitatory = hours.get("invitatory");
            if (invitatory == null && canUseMemorialTemporalFallback()) invitatory = temporalHours.get("invitatory");
            if (invitatory != null) intent.putExtra(HoursV5ReaderActivity.EXTRA_INVITATORY,
                    hourExtras(localHourIntent(invitatory, false)));
            HourEntry lauds = hours.get("lauds");
            if (lauds == null && canUseMemorialTemporalFallback()) lauds = temporalHours.get("lauds");
            if (lauds != null) intent.putExtra(HoursV5ReaderActivity.EXTRA_INVITATORY_LAUDS,
                    hourExtras(localHourIntent(lauds, false)));
        }
        startActivity(intent);
    }
    private String hourExtras(Intent intent) {
        JSONObject options = new JSONObject();
        android.os.Bundle extras = intent.getExtras();
        if (extras == null) return options.toString();
        for (String key : extras.keySet()) {
            String value = extras.getString(key);
            if (value != null) try { options.put(key, value); }
            catch (org.json.JSONException invalid) { throw new IllegalStateException(invalid); }
        }
        return options.toString();
    }
    private Intent localHourIntent(HourEntry entry, boolean temporalFallback) {
        Intent intent = new Intent(this, HoursV5ReaderActivity.class);
        intent.putExtra(HoursV5ReaderActivity.EXTRA_LITURGICAL_DATE, key(selectedDate));
        intent.putExtra(HoursV5ReaderActivity.EXTRA_VOLUME_ID, entry.volume.id); intent.putExtra(HoursV5ReaderActivity.EXTRA_FILE_PATH, entry.filePath); intent.putExtra(HoursV5ReaderActivity.EXTRA_FRAGMENT, entry.fragment); intent.putExtra(HoursV5ReaderActivity.EXTRA_TITLE, entry.title); intent.putExtra(HoursV5ReaderActivity.EXTRA_SUBTITLE, entry.subtitle); intent.putExtra(HoursV5ReaderActivity.EXTRA_SCROLL_TEXT, entry.scrollText); intent.putExtra(HoursV5ReaderActivity.EXTRA_HOUR_KEY, entry.key);
        // First Vespers belong to tomorrow. Never overlay today's memorial or common.
        if (entry.firstVespers) return intent;
        if (canUseMemorialTemporalFallback() && ("lauds".equals(entry.key) || "vespers".equals(entry.key))
                && temporalHours.containsKey(entry.key)) {
            HoursLink saint = selectedOffice.getOffice();
            HourEntry temporal = temporalHours.get(entry.key);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_SAINT_VOLUME, saint.volume.id);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_SAINT_INDEX, saint.tocIndex);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_SAINT_TITLE, saint.title);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_OFFICE_RANK, saint.liturgicalRank);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_VOLUME_ID, temporal.volume.id);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_FILE_PATH, temporal.filePath);
            intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_FRAGMENT, temporal.fragment);
            if (selectedCommon != null) {
                intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_FILE_PATH, selectedCommon.filePath);
                intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_FRAGMENT, selectedCommon.fragment);
                intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_TITLE, selectedCommon.title);
            }
            return intent;
        }
        if (!temporalFallback && selectedOffice != null && selectedOffice.getSource() == HoursOfficeSource.PROPER) {
            String rank = selectedOffice.getOffice().liturgicalRank == null ? "" : selectedOffice.getOffice().liturgicalRank; intent.putExtra(HoursV5ReaderActivity.EXTRA_OFFICE_RANK, rank);
            HourEntry temporal = temporalHours.get(entry.key);
            if (temporal != null && temporal.volume != null) { intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_VOLUME_ID, temporal.volume.id); intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_FILE_PATH, temporal.filePath); intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_FRAGMENT, temporal.fragment); intent.putExtra(HoursV5ReaderActivity.EXTRA_TEMPORAL_SCROLL_TEXT, temporal.scrollText); }
            if (selectedCommon != null) { intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_VOLUME_ID, selectedOffice.getOffice().volume.id); intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_FILE_PATH, selectedCommon.filePath); intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_FRAGMENT, selectedCommon.fragment); intent.putExtra(HoursV5ReaderActivity.EXTRA_COMMON_TITLE, selectedCommon.title); }
        }
        return intent;
    }
    private void openMassWord() {
        Intent intent = new Intent(this, MassReadingsActivity.class);
        intent.putExtra(MassReadingsActivity.EXTRA_YEAR, selectedDate.get(Calendar.YEAR));
        intent.putExtra(MassReadingsActivity.EXTRA_MONTH, selectedDate.get(Calendar.MONTH));
        intent.putExtra(MassReadingsActivity.EXTRA_DAY, selectedDate.get(Calendar.DAY_OF_MONTH));
        startActivity(intent);
    }
    private void chooseDate() { new DatePickerDialog(this, (view, year, month, day) -> { selectedDate.clear(); selectedDate.set(year, month, day, 12, 0, 0); loadDate(); }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show(); }
    private void moveDay(int amount) { selectedDate.add(Calendar.DATE, amount); loadDate(); }
    private Calendar selectedDate() { Calendar now = Calendar.getInstance(); Calendar c = Calendar.getInstance(); c.clear(); if (!getIntent().hasExtra(EXTRA_YEAR)) {
        String stored = getSharedPreferences("hours_navigation", MODE_PRIVATE).getString("last_date", "");
        try {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            format.setLenient(false);
            if (stored != null && stored.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                c.setTime(format.parse(stored)); c.set(Calendar.HOUR_OF_DAY, 12); return c;
            }
        } catch (java.text.ParseException ignored) { }
    } c.set(getIntent().getIntExtra(EXTRA_YEAR, now.get(Calendar.YEAR)), getIntent().getIntExtra(EXTRA_MONTH, now.get(Calendar.MONTH)), getIntent().getIntExtra(EXTRA_DAY, now.get(Calendar.DAY_OF_MONTH)), 12, 0, 0); return c; }
    private String key(Calendar c) { return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)); }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setLayoutParams(new LinearLayout.LayoutParams(-1, -2)); return l; }
    private TextView action(String value) { TextView v = text(value, 30, R.color.wine, false); v.setGravity(Gravity.CENTER); return v; }
    private TextView text(String value, int sp, int colorRes, boolean bold) { TextView v = new TextView(this); v.setText(value); v.setTextSize(sp); v.setTextColor(color(colorRes)); if (bold) v.setTypeface(v.getTypeface(), Typeface.BOLD); return v; }
    @SuppressWarnings("deprecation") private int color(int res) { return getResources().getColor(res); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
