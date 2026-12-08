package com.fabri.ministerium;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.WebView;

import org.json.JSONObject;

/** Preferencias persistentes de lectura compartidas por TODOS los lectores. */
public final class ReaderPreferences {
    private static final String PREFS = "reader_settings";
    private static final String SIZE = "global_text_zoom";
    private static final String FAMILY = "global_font_family";
    private static final String WEIGHT = "global_font_weight";
    private static final String LINE = "global_line_height";
    private static final String MARGIN = "global_reader_margin";
    private static final String BOOK_FAMILY_PREFIX = "book_font_family_";

    public static final String SERIF = "serif";
    public static final String SANS = "sans-serif";
    public static final String MONO = "monospace";
    public static final String PALATINO = "Palatino";
    public static final String MARGIN_WIDE = "wide";
    public static final String MARGIN_STANDARD = "standard";
    public static final String MARGIN_NARROW = "narrow";

    private ReaderPreferences() {}

    public static int textZoom(Context context) { return values(context).getInt(SIZE, migrateLegacySize(context)); }
    public static void setTextZoom(Context context, int value) { values(context).edit().putInt(SIZE, clamp(value, 80, 180)).apply(); }
    public static int changeTextZoom(Context context, int delta) { int next = clamp(textZoom(context) + delta, 80, 180); setTextZoom(context, next); return next; }
    public static String family(Context context) { return sanitizeFamily(values(context).getString(FAMILY, SERIF)); }
    public static void setFamily(Context context, String value) { values(context).edit().putString(FAMILY, sanitizeFamily(value)).apply(); }
    public static String familyFor(Context context, String sourceKey) {
        if (sourceKey == null || sourceKey.trim().isEmpty()) return family(context);
        return sanitizeFamily(values(context).getString(BOOK_FAMILY_PREFIX + safeKey(sourceKey), family(context)));
    }
    public static void setFamilyFor(Context context, String sourceKey, String value) {
        if (sourceKey == null || sourceKey.trim().isEmpty()) { setFamily(context, value); return; }
        values(context).edit().putString(BOOK_FAMILY_PREFIX + safeKey(sourceKey), sanitizeFamily(value)).apply();
    }
    public static int weight(Context context) { return clamp(values(context).getInt(WEIGHT, 400), 300, 700); }
    public static void setWeight(Context context, int value) { values(context).edit().putInt(WEIGHT, clamp(value, 300, 700)).apply(); }
    public static float lineHeight(Context context) { return Math.max(1.25f, Math.min(2.1f, values(context).getFloat(LINE, 1.4f))); }
    public static void setLineHeight(Context context, float value) { values(context).edit().putFloat(LINE, Math.max(1.25f, Math.min(2.1f, value))).apply(); }
    public enum Space {
        BEFORE("Antes del párrafo", 8), AFTER("Después del párrafo", 6),
        STANZA("Entre estrofas", 8), UNIT("Entre unidades litúrgicas", 12);
        final String label;
        final int initial;
        Space(String label, int initial) { this.label = label; this.initial = initial; }
    }

    public static int spacing(Context context, Space dimension) {
        return clamp(values(context).getInt("spacing_" + dimension.name(), dimension.initial), 0, 32);
    }

    public static void setSpacing(Context context, Space dimension, int dp) {
        values(context).edit().putInt("spacing_" + dimension.name(), clamp(dp, 0, 32)).apply();
    }

    public static String margin(Context context) {
        String value = values(context).getString(MARGIN, MARGIN_STANDARD);
        if (MARGIN_WIDE.equals(value) || MARGIN_NARROW.equals(value)) return value;
        return MARGIN_STANDARD;
    }
    public static void setMargin(Context context, String value) {
        String safe = MARGIN_WIDE.equals(value) || MARGIN_NARROW.equals(value) ? value : MARGIN_STANDARD;
        values(context).edit().putString(MARGIN, safe).apply();
    }
    public static int horizontalPaddingPx(Context context) {
        String value = margin(context);
        if (MARGIN_WIDE.equals(value)) return 52;
        if (MARGIN_NARROW.equals(value)) return 14;
        return 28;
    }
    public static int maximumColumnWidthCss(Context context) {
        String value = margin(context);
        if (MARGIN_WIDE.equals(value)) return 780;
        if (MARGIN_NARROW.equals(value)) return 1040;
        return 880;
    }

    public static String palatinoCssStack() {
        return "'Palatino Linotype','Book Antiqua','URW Palladio L',Palatino,serif";
    }

    private static String cssFamily(Context context) {
        return cssStack(family(context));
    }

    private static String cssStack(String selected) {
        if (PALATINO.equals(selected)) return palatinoCssStack();
        if (SANS.equals(selected)) return "Roboto,'Helvetica Neue',Arial,sans-serif";
        if (MONO.equals(selected)) return "'Roboto Mono','Droid Sans Mono','Courier New',monospace";
        return "'Noto Serif','Droid Serif',Georgia,'Times New Roman',serif";
    }

    public static void reset(Context context) {
        android.content.SharedPreferences.Editor edit = values(context).edit()
                .remove(SIZE).remove(FAMILY).remove(WEIGHT).remove(LINE).remove(MARGIN);
        for (Space dimension : Space.values()) edit.remove("spacing_" + dimension.name());
        edit.apply();
    }
    public static void apply(Context context, WebView webView, boolean ignoredLegacyPreserveTypeface) {
        if (webView == null) return;
        webView.getSettings().setTextZoom(textZoom(context));
        applyInternal(context, webView, cssFamily(context));
    }
    public static void applyPalatino(Context context, WebView webView) {
        if (webView == null) return;
        webView.getSettings().setTextZoom(textZoom(context));
        applyInternal(context, webView, palatinoCssStack());
    }
    public static void applyForSource(Context context, WebView webView, String sourceKey) {
        if (webView == null) return;
        webView.getSettings().setTextZoom(textZoom(context));
        applyInternal(context, webView, cssStack(familyFor(context, sourceKey)));
    }

    static void preview(Context context, WebView webView) {
        webView.getSettings().setTextZoom(textZoom(context));
        applyCss(context, webView, cssFamily(context), true);
    }

    private static void applyCss(Context context, WebView webView, String family, boolean preview) {
        ReaderVisualPalette palette = ReaderVisualPalette.from(context);
        int horizontal = horizontalPaddingPx(context);
        int maximumColumn = maximumColumnWidthCss(context);
        String css = "html,body{" + palette.bodyPaletteCss() + "}body{font-family:" + family
                + "!important;font-weight:" + weight(context) + "!important;line-height:"
                + lineHeight(context) + "!important;width:100%!important;max-width:"
                + maximumColumn + "px!important;"
                + "margin-left:auto!important;margin-right:auto!important;padding-left:" + horizontal
                + "px!important;padding-right:" + horizontal + "px!important;box-sizing:border-box!important;}"
                + "body *{font-family:" + family + "!important;}"
                + "[data-ministerium-block]{border-top:1px solid "
                + palette.divider + "!important;padding-top:.72em!important;margin-top:1.05em!important;}"
                + "[data-ministerium-block^='hymn'],"
                + "[data-ministerium-block^='reading'],"
                + "[data-ministerium-block^='gospel'],"
                + "[data-ministerium-block^='intercessions']{"
                + "color:" + palette.accent + "!important;-webkit-text-fill-color:" + palette.accent + "!important;"
                + "font-weight:600!important;}"
                + "@media(min-width:700px){body{padding-left:" + (horizontal + 12)
                + "px!important;padding-right:" + (horizontal + 12) + "px!important;}}";
        String capture = preview
                ? "var n=document.elementFromPoint(innerWidth/2,Math.min(innerHeight/3,180));"
                    + "var top=n?n.getBoundingClientRect().top:0;"
                : "";
        String restore = preview
                ? "if(n)requestAnimationFrame(function(){if(document.contains(n))"
                    + "scrollBy(0,n.getBoundingClientRect().top-top);});"
                : "";
        String script = "(function(){" + capture + "var s=document.getElementById('ministerium-reader-prefs');"
                + "if(!s){s=document.createElement('style');s.id='ministerium-reader-prefs';document.head.appendChild(s);}"
                + "s.textContent=" + JSONObject.quote(css) + ";" + restore + "})()";
        webView.evaluateJavascript(script, null);
    }

    private static void applyInternal(Context context, WebView webView, String family) {
        applyCss(context, webView, family, false);
        ReaderEditorialEnhancer.apply(context, webView);
        SpanishGospelCanticleEnhancer.inject(webView);
        HoursSeasonFilter.apply(context, webView);

        if (context instanceof HoursReaderActivity
                || context instanceof LatinHoursReaderActivity) {
            MissalAlternativeOptions31.inject(webView);
            HoursProperPrayerFix41.inject(webView);
        }
    }

    private static String sanitizeFamily(String value) {
        if (SANS.equals(value) || MONO.equals(value) || PALATINO.equals(value)) return value;
        return SERIF;
    }
    private static String safeKey(String value) { return value.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_"); }
    private static int migrateLegacySize(Context context) {
        SharedPreferences values = values(context);
        if (values.contains("bible_text_zoom")) return values.getInt("bible_text_zoom", 112);
        if (values.contains("epub_text_zoom")) return values.getInt("epub_text_zoom", 110);
        return 110;
    }
    private static SharedPreferences values(Context context) { return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}
