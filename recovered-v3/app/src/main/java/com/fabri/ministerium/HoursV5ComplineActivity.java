package com.fabri.ministerium;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Native semantic reader for Compline. No WebView and no EPUB rendering. */
public class HoursV5ComplineActivity extends ThemedActivity {
    public static final String EXTRA_YEAR = "v5_compline_year";
    public static final String EXTRA_MONTH = "v5_compline_month";
    public static final String EXTRA_DAY = "v5_compline_day";

    private LinearLayout content;
    private Calendar selectedDate;
    private JSONArray hymns = new JSONArray();
    private int hymnIndex = 0;
    private int hymnPosition = -1;
    private LinearLayout hymnContainer;

    @Override protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.apply(this);
        super.onCreate(savedInstanceState);
        selectedDate = selectedDate();
        setContentView(buildScreen());
        load();
    }

    private View buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        NativeUi.readerPage(scroll);
        content = column();
        content.setPadding(dp(22), dp(18), dp(22), dp(34));
        NativeUi.addCenteredRoot(scroll, content, 820);

        content.addView(NativeUi.header(this, "Completas", true));

        TextView date = text(dateLabel(), 13, R.color.muted, false);
        date.setPadding(0, 0, 0, dp(14));
        content.addView(date);
        android.widget.Button mode = new android.widget.Button(this);
        mode.setAllCaps(false);
        mode.setText(LiturgyPreferences.mode(this).label);
        mode.setOnClickListener(v -> LiturgyPreferences.choose(this, () ->
                mode.setText(LiturgyPreferences.mode(this).label)));
        content.addView(mode);
        return scroll;
    }

    @Override protected void onResume() {
        super.onResume();
        if (content != null) NativeUi.refreshReader(findViewById(android.R.id.content));
    }

    private void load() {
        try {
            JSONObject data = ComplineContentRepository.load(this);
            LiturgicalDay day = LiturgicalResolver.resolve(this, selectedDate);
            boolean christmasEve = selectedDate.get(Calendar.MONTH) == Calendar.DECEMBER
                    && selectedDate.get(Calendar.DAY_OF_MONTH) == 24;
            if (christmasEve) {
                Calendar christmas = (Calendar) selectedDate.clone();
                christmas.add(Calendar.DATE, 1);
                day = LiturgicalResolver.resolve(this, christmas);
            }
            LiturgicalEvent celebration = LiturgicalResolver.primaryEvent(
                    LiturgicalCalendarRepository.eventsFor(this, selectedDate));
            // When a solemnity is celebrated on this date, use Compline after its II Vespers.
            int formDay = christmasEve ? Calendar.SATURDAY
                    : celebration != null && celebration.isSolemnity()
                    ? Calendar.SUNDAY : selectedDate.get(Calendar.DAY_OF_WEEK);
            JSONObject form = ComplineContentRepository.formForDay(data, formDay);
            if (form == null) throw new IllegalStateException("Formulario ausente");

            String season = day.temporalOffice == null || day.temporalOffice.volume == null
                    ? "ordinary" : day.temporalOffice.volume.id;
            int ordinaryWeek = LiturgicalResolver.ordinaryWeekNumber(selectedDate);
            data.put("_ordinaryWeek", ordinaryWeek);

            String volume = ComplineContentRepository.liturgicalVolume(season, ordinaryWeek);
            roleBlock("CELEBRACIÓN", day.celebration,
                    "Tomo " + volume + (ordinaryWeek > 0 ? " · Semana " + ordinaryWeek : "")
                            + " · " + (christmasEve ? "Después de I Vísperas de Navidad" : form.optString("title", "Completas")));

            JSONObject invocation = ComplineContentRepository.invocation(data);
            String invocationBody = joinNonEmpty(invocation.optString("verse", ""),
                    invocation.optString("response", ""), invocation.optString("doxology", ""));
            if (!"lent".equals(ComplineContentRepository.normalizeSeason(season))) {
                invocationBody = joinNonEmpty(invocationBody,
                        invocation.optString("alleluiaOutsideLent", ""));
            }
            roleBlock("INVOCACIÓN", "Invocación inicial", invocationBody);

            roleBlock("RÚBRICA", "Examen de conciencia",
                    ComplineContentRepository.examinationRubric(data));
            roleBlock("INVITACIÓN", "Invitación al examen de conciencia",
                    ComplineContentRepository.penitentialIntroduction(data));
            renderPenance(data);

            hymns = ComplineContentRepository.hymnsForSeason(data, season);
            renderHymn();
            renderKindArray("SALMODIA", "Salmodia", form.optJSONArray("psalmody"));

            JSONObject reading = form.optJSONObject("shortReading");
            if (reading != null) roleBlock("LECTURA", reading.optString("reference", "Lectura breve"),
                    reading.optString("text", ""));
            renderStringArray("RESPONSORIO", "Responsorio breve", form.optJSONArray("responsory"));
            renderKindArray("CÁNTICO", "Cántico evangélico", form.optJSONArray("gospelCanticle"));
            roleBlock("ORACIÓN", "Oración conclusiva", form.optString("prayer", ""));
            for (HoursBlock blessing : HoursConclusion.formulas(this, "compline", LiturgyPreferences.mode(this))) {
                roleBlock("CONCLUSIÓN", "Bendición", blessing.getBody());
            }
            boolean easter = "easter".equals(ComplineContentRepository.normalizeSeason(season));
            JSONArray marian = ComplineContentRepository.marianAntiphons(data, easter);
            if (marian.length() > 0) {
                LinearLayout antiphon = column();
                if (marian.length() > 1) {
                    android.widget.Button select = new android.widget.Button(this);
                    select.setAllCaps(false);
                    select.setText("Elegir antífona mariana");
                    String[] titles = new String[marian.length()];
                    for (int i = 0; i < titles.length; i++) {
                        titles[i] = marian.getJSONObject(i).getString("title");
                    }
                    select.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
                            .setTitle("Antífona mariana")
                            .setItems(titles, (dialog, index) -> showMarian(antiphon, marian.optJSONObject(index)))
                            .setNegativeButton("Cerrar", null).show());
                    content.addView(select);
                }
                content.addView(antiphon);
                showMarian(antiphon, marian.optJSONObject(0));
            }
        } catch (Exception error) {
            roleBlock("ESTADO", "Completas no disponibles",
                    "El paquete semántico local no pudo resolverse. No se cargará contenido de otro día como sustitución.");
        }
    }

    private void showMarian(LinearLayout container, JSONObject item) {
        if (item == null) return;
        container.removeAllViews();
        addRoleBlock(container, "ANTÍFONA MARIANA", item.optString("title"),
                item.optString("text"));
    }

    private void renderPenance(JSONObject data) {
        JSONArray formulas = ComplineContentRepository.penitentialFormulas(data);
        if (formulas.length() == 0) return;
        JSONObject first = formulas.optJSONObject(0);
        roleBlock("ACTO PENITENCIAL", first == null ? "Acto penitencial" : first.optString("title", "Acto penitencial"),
                first == null ? "" : first.optString("text", ""));
        String conclusion = ComplineContentRepository.penitentialConclusion(data);
        if (!conclusion.isEmpty()) roleBlock("ORACIÓN", "Conclusión penitencial", conclusion);
    }

    private void renderHymn() {
        if (hymnContainer != null) content.removeView(hymnContainer);
        hymnContainer = column();
        int insertion = hymnPosition < 0 ? content.getChildCount() : Math.min(hymnPosition, content.getChildCount());
        hymnPosition = insertion;
        content.addView(hymnContainer, insertion);
        if (hymns.length() == 0) return;

        JSONObject hymn = hymns.optJSONObject(Math.max(0, Math.min(hymnIndex, hymns.length() - 1)));
        if (hymn == null) return;
        addRoleBlock(hymnContainer, "HIMNO", hymn.optString("title", "Himno"), hymn.optString("text", ""));
        if (hymns.length() > 1) {
            TextView change = text("Cambiar himno", 14, R.color.wine, true);
            change.setGravity(Gravity.CENTER);
            change.setPadding(dp(12), dp(11), dp(12), dp(11));
            change.setBackgroundResource(R.drawable.bg_button_secondary);
            change.setOnClickListener(v -> {
                hymnIndex = (hymnIndex + 1) % hymns.length();
                renderHymn();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, 0, 0, dp(10));
            hymnContainer.addView(change, lp);
        }
    }

    private void renderKindArray(String role, String title, JSONArray array) {
        if (array == null || array.length() == 0) return;
        StringBuilder body = new StringBuilder();
        java.util.List<int[]> sentences = new java.util.ArrayList<>();
        java.util.List<int[]> headings = new java.util.ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) continue;
            String text = item.optString("text", "").trim();
            if (text.isEmpty()) continue;
            if (body.length() > 0) body.append("\n\n");
            int start = body.length();
            body.append(text);
            String kind = item.optString("kind");
            if ("subtitle".equals(kind)) sentences.add(new int[]{start, body.length()});
            if ("psalm_title".equals(kind) || "canticle_title".equals(kind))
                headings.add(new int[]{start, body.length()});
        }
        ReaderVisualPalette palette = ReaderVisualPalette.from(this);
        android.text.SpannableString styled = new android.text.SpannableString(
                HoursPrayerTypography.format(body.toString(), HoursBlockType.PSALMODY,
                        android.graphics.Color.parseColor(palette.accent),
                        android.graphics.Color.parseColor(palette.muted)));
        for (int[] range : sentences) {
            alignParagraph(styled, range, android.text.Layout.Alignment.ALIGN_OPPOSITE);
            styled.setSpan(new android.text.style.RelativeSizeSpan(.85f), range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new android.text.style.StyleSpan(Typeface.ITALIC), range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor(palette.muted)),
                    range[0], range[1], android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        for (int[] range : headings) alignParagraph(styled, range, android.text.Layout.Alignment.ALIGN_CENTER);
        addRoleBlock(content, role, title, body.toString(), styled);
    }

    private void alignParagraph(android.text.SpannableString text, int[] range, android.text.Layout.Alignment alignment) {
        int end = range[1] < text.length() && text.charAt(range[1]) == '\n' ? range[1] + 1 : range[1];
        text.setSpan(new android.text.style.AlignmentSpan.Standard(alignment), range[0], end,
                android.text.Spanned.SPAN_PARAGRAPH);
    }

    private void renderStringArray(String role, String title, JSONArray array) {
        if (array == null || array.length() == 0) return;
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < array.length(); i++) {
            String value = array.optString(i, "").trim();
            if (value.isEmpty()) continue;
            if (body.length() > 0) body.append("\n");
            body.append(value);
        }
        roleBlock(role, title, body.toString());
    }

    private void roleBlock(String role, String title, String body) {
        addRoleBlock(content, role, title, body);
    }

    private void addRoleBlock(LinearLayout parent, String role, String title, String body) {
        addRoleBlock(parent, role, title, body, null);
    }

    private void addRoleBlock(LinearLayout parent, String role, String title, String body, CharSequence styled) {
        if ((title == null || title.trim().isEmpty()) && (body == null || body.trim().isEmpty())) return;
        LinearLayout card = column();
        NativeUi.readerPanel(card);
        TextView roleView = text(role, 10, R.color.muted, true);
        roleView.setLetterSpacing(.10f);
        card.addView(roleView);
        if (title != null && !title.trim().isEmpty()) {
            TextView t = text(title.trim(), 18, R.color.wine, true);
            t.setPadding(0, dp(3), 0, 0);
            card.addView(t);
        }
        if (body != null && !body.trim().isEmpty()) {
            TextView b = text(body.trim(), 16, R.color.ink, false);
            b.setPadding(0, dp(7), 0, 0);
            NativeUi.readerBody(this, b);
            ReaderVisualPalette palette = ReaderVisualPalette.from(this);
            b.setText(styled != null ? styled : HoursPrayerTypography.format(body.trim(),
                    "RÚBRICA".equals(role) ? HoursBlockType.RUBRIC : HoursBlockType.TEXT,
                    android.graphics.Color.parseColor(palette.accent),
                    android.graphics.Color.parseColor(palette.muted)));
            String sourceKey = studySourceKey(selectedDate, role, title);
            ReaderContext context = new ReaderContext("Liturgia de las Horas", sourceKey,
                    "Completas", dateLabel(), "Oración", true);
            TextViewReaderChrome.attachStudy(this, b, context, StudyStore.forSource(this, sourceKey));
            card.addView(b);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(10));
        parent.addView(card, lp);
    }

    // Identity is independent of text formatting and offsets: editorial corrections must not
    // create a new annotation namespace. Alternatives have distinct titles within each role.
    static String studySourceKey(Calendar date, String role, String title) {
        String unit = java.util.UUID.nameUUIDFromBytes(
                (role + "\n" + title).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        return String.format(Locale.ROOT, "compline:%04d-%02d-%02d:%s",
                date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1,
                date.get(Calendar.DAY_OF_MONTH), unit);
    }

    private String joinNonEmpty(String... values) {
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) continue;
            if (result.length() > 0) result.append("\n");
            result.append(value.trim());
        }
        return result.toString();
    }

    private Calendar selectedDate() {
        Calendar now = Calendar.getInstance();
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(getIntent().getIntExtra(EXTRA_YEAR, now.get(Calendar.YEAR)),
                getIntent().getIntExtra(EXTRA_MONTH, now.get(Calendar.MONTH)),
                getIntent().getIntExtra(EXTRA_DAY, now.get(Calendar.DAY_OF_MONTH)), 12, 0, 0);
        return c;
    }

    private String dateLabel() {
        return new SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", new Locale("es", "EC"))
                .format(selectedDate.getTime());
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return l;
    }

    private TextView text(String value, int sp, int colorRes, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(sp);
        v.setTextColor(color(colorRes));
        if (bold) v.setTypeface(v.getTypeface(), Typeface.BOLD);
        return v;
    }

    @SuppressWarnings("deprecation")
    private int color(int res) { return getResources().getColor(res); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
