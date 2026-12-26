package com.fabri.ministerium;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DailyHoursRepository {
    private static final Pattern ANCHOR = Pattern.compile(
            "<a\\s+[^>]*href=[\\\"']([^\\\"']+)[\\\"'][^>]*>(.*?)</a>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private DailyHoursRepository() {}

    public static List<HourEntry> hoursFor(Context context, HoursLink office,
                                           Calendar selectedDate)
            throws Exception {
        List<HourEntry> result = new ArrayList<>();
        if (office == null) return result;

        List<EpubTocEntry> toc = EpubUtils.tableOfContents(context, office.volume);
        if (office.tocIndex < 0 || office.tocIndex >= toc.size()) return result;
        EpubTocEntry day = toc.get(office.tocIndex);

        Map<String, Target> links = links(context, office.volume, day, toc, office.tocIndex);
        // Some proper offices are printed inline without an hour navigation table.
        // Only accept headings inside the selected celebration's TOC boundary.
        if ("sanctoral".equals(office.volume.id) && office.isFeastOrSolemnity()) {
            File root = EpubUtils.ensureExtracted(context, office.volume);
            String section = SaintOfficeRepository.saintSection(toc, office.tocIndex, day,
                    read(new File(root, day.filePath)));
            for (Map.Entry<String, Target> target : inlineTargets(day.filePath, section).entrySet()) {
                if (!links.containsKey(target.getKey())) links.put(target.getKey(), target.getValue());
            }
        }
        Target invitatory = first(links.get("IN"),
                targetFromToc(toc, office.tocIndex, "INVITATORIO"),
                new Target(day.filePath, day.fragment));
        Target officeTarget = first(links.get("O"),
                targetFromToc(toc, office.tocIndex, "OFICIO DE LECTURAS", "OFICIO"));
        if (officeTarget == null && selectedDate != null && "lent".equals(office.volume.id)) {
            File root = EpubUtils.ensureExtracted(context, office.volume);
            String page = read(new File(root, day.filePath));
            if (HoursLent.office(page, selectedDate.get(Calendar.YEAR)) != null) {
                officeTarget = new Target(day.filePath, day.fragment);
            }
        }
        Target laudsTarget = first(links.get("L"),
                targetFromToc(toc, office.tocIndex, "LAUDES"));
        Target middleTarget = first(links.get("M"),
                targetFromToc(toc, office.tocIndex, "HORA INTERMEDIA", "TERCIA", "SEXTA", "NONA"));

        add(result, "invitatory", "Invitatorio", "Comienzo de la oración del día",
                office.volume, invitatory, "INVITATORIO", false);
        add(result, "office", "Oficio de lecturas", "Lecturas y salmodia",
                office.volume, officeTarget, "", false);
        add(result, "lauds", "Laudes", "Oración de la mañana",
                office.volume, laudsTarget, "", true);
        add(result, "terce", "Tercia", "Oración de media mañana",
                office.volume, middleTarget, "Tercia", false);
        add(result, "sext", "Sexta", "Oración del mediodía",
                office.volume, middleTarget, "Sexta", false);
        add(result, "none", "Nona", "Oración de media tarde",
                office.volume, middleTarget, "Nona", false);

        Target vespers = links.containsKey("2V") ? links.get("2V") : links.get("V");
        vespers = first(vespers,
                targetFromToc(toc, office.tocIndex, "II VÍSPERAS", "VÍSPERAS II", "VÍSPERAS"));
        HoursVolume vespersVolume = office.volume;
        String vespersTitle = "Vísperas";
        String vespersSubtitle = "Oración de la tarde";
        HoursEvening evening = selectedDate == null ? null : HoursEvening.resolve(context, selectedDate);
        if (evening != null && evening.first) {
            LiturgicalDay next = LiturgicalResolver.resolve(context, evening.date);
            HoursOfficeOption option = HoursV5OfficePolicy.resolve(next).getDefaultOption();
            HoursLink officeTomorrow = option == null ? null : option.getOffice();
            LiturgicalEvent event = LiturgicalResolver.primaryEvent(
                    LiturgicalCalendarRepository.eventsFor(context, evening.date));
            // A missing sanctoral solemnity cannot borrow an ordinary weekday's Vespers.
            if (event != null && event.isSolemnity() && officeTomorrow != null
                    && !officeTomorrow.isFeastOrSolemnity()
                    && !LiturgicalResolver.isCelebrationTemporal(officeTomorrow.title, event.summary)) {
                officeTomorrow = null;
            }
            vespers = firstVespers(context, officeTomorrow);
            if (vespers != null) {
                vespersVolume = officeTomorrow.volume;
                vespersTitle = "Vísperas I";
                vespersSubtitle = "Primeras Vísperas · " + officeTomorrow.title;
            }
        }
        if (vespers != null) {
            result.add(new HourEntry("vespers", vespersTitle, vespersSubtitle,
                    vespersVolume, vespers.path, vespers.fragment, "", true,
                    evening != null && evening.first));
        }

        String complineSubtitle = "Oración antes del descanso";
        if (evening != null && evening.first) {
            complineSubtitle = "Después de las I Vísperas";
        } else if (evening != null && evening.complineDay == Calendar.SUNDAY) {
            complineSubtitle = "Después de las II Vísperas";
        }
        result.add(new HourEntry("compline", "Completas", complineSubtitle,
                HoursRepository.find("ordinary"), "semantic/compline-es.json",
                "", "", false));
        return result;
    }

    private static Target firstVespers(Context context, HoursLink sundayOffice)
            throws Exception {
        if (sundayOffice == null) return null;
        List<EpubTocEntry> toc = EpubUtils.tableOfContents(context, sundayOffice.volume);
        if (sundayOffice.tocIndex < 0 || sundayOffice.tocIndex >= toc.size()) return null;
        EpubTocEntry day = toc.get(sundayOffice.tocIndex);
        Map<String, Target> targets = links(context, sundayOffice.volume, day, toc, sundayOffice.tocIndex);
        if ("sanctoral".equals(sundayOffice.volume.id)) {
            File root = EpubUtils.ensureExtracted(context, sundayOffice.volume);
            String section = SaintOfficeRepository.saintSection(toc, sundayOffice.tocIndex, day,
                    read(new File(root, day.filePath)));
            return first(targets.get("1V"), inlineTargets(day.filePath, section).get("1V"));
        }
        Target found = first(targets.get("1V"),
                targetFromToc(toc, sundayOffice.tocIndex, "I VÍSPERAS", "PRIMERAS VÍSPERAS", "VÍSPERAS I"));
        if (found != null) return found;
        // Some solemnities print their I Vespers on the celebration's opening page
        // without an id or a TOC child (e.g. Christmas). Require an explicit heading.
        File root = EpubUtils.ensureExtracted(context, sundayOffice.volume);
        Matcher headings = Pattern.compile("(?is)<p\\b[^>]*>(.*?)</p>").matcher(read(new File(root, day.filePath)));
        while (headings.find()) {
            if (normalize(headings.group(1).replaceAll("<[^>]+>", " ")).equals("I VISPERAS")) {
                return new Target(day.filePath, day.fragment);
            }
        }
        return null;
    }

    private static Target first(Target... targets) {
        if (targets == null) return null;
        for (Target target : targets) if (target != null) return target;
        return null;
    }

    /**
     * Fallback over the already-clean TOC. It never reopens the source EPUB.
     * This keeps cards usable even when one editorial navigation link is absent.
     */
    private static Target targetFromToc(List<EpubTocEntry> toc, int dayIndex,
                                        String... labels) {
        if (toc == null || dayIndex < 0 || dayIndex >= toc.size()) return null;
        EpubTocEntry day = toc.get(dayIndex);
        int dayDepth = day.depth;
        for (int i = dayIndex + 1; i < toc.size(); i++) {
            EpubTocEntry entry = toc.get(i);
            if (entry.depth <= dayDepth) break;
            String title = normalize(entry.title);
            for (String label : labels) {
                String wanted = normalize(label);
                if (title.equals(wanted) || title.startsWith(wanted + " ")) {
                    return new Target(entry.filePath, entry.fragment);
                }
            }
        }
        return null;
    }

    private static void add(List<HourEntry> result, String key, String title,
                            String subtitle, HoursVolume volume, Target target,
                            String scrollText, boolean showIntentions) {
        if (target == null) return;
        result.add(new HourEntry(key, title, subtitle, volume, target.path,
                target.fragment, scrollText, showIntentions));
    }

    private static Map<String, Target> links(Context context, HoursVolume volume,
                                             EpubTocEntry day, List<EpubTocEntry> toc, int tocIndex) throws Exception {
        String sourcePath = day.filePath;
        if ("sanctoral".equals(volume.id) && day.fragment != null && !day.fragment.isEmpty()) {
            File root = EpubUtils.ensureExtracted(context, volume);
            String section = SaintOfficeRepository.saintSection(toc, tocIndex, day, read(new File(root, sourcePath)));
            return legacyLinks(sourcePath, section);
        }
        if (CleanHoursAssets.isAvailable(context, volume.id)) {
            Map<String, CleanHoursAssets.NavigationTarget> clean =
                    CleanHoursAssets.navigation(context, volume.id, sourcePath);
            Map<String, Target> result = new LinkedHashMap<>();
            for (Map.Entry<String, CleanHoursAssets.NavigationTarget> entry : clean.entrySet()) {
                CleanHoursAssets.NavigationTarget target = entry.getValue();
                result.put(entry.getKey(), new Target(target.path, target.fragment));
            }
            if (result.isEmpty() && "advent".equals(volume.id)) {
                for (Map.Entry<String, String> entry : HoursLateAdvent.targets(context, sourcePath).entrySet()) {
                    result.put(entry.getKey(), new Target(entry.getValue(), ""));
                }
            }
            if (result.containsKey("1V") && !result.containsKey("V")) {
                result.put("V", result.get("1V"));
            }
            return result;
        }

        File root = EpubUtils.ensureExtracted(context, volume);
        File dayFile = new File(root, sourcePath);
        return legacyLinks(sourcePath, read(dayFile));
    }

    private static final Pattern INLINE_HEADING = Pattern.compile(
            "(?is)<(?:p|h[1-6])\\b[^>]*?\\bid=[\"']([^\"']+)[\"'][^>]*>(.*?)</(?:p|h[1-6])>");

    private static String inlineKey(String label) {
        switch (normalize(label.replaceAll("<[^>]+>", " "))) {
            case "INVITATORIO": return "IN";
            case "OFICIO DE LECTURA": case "OFICIO DE LECTURAS": return "O";
            case "LAUDES": return "L";
            case "HORA INTERMEDIA": return "M";
            case "I VISPERAS": case "VISPERAS I": return "1V";
            case "II VISPERAS": case "VISPERAS II": return "2V";
            case "VISPERAS": return "V";
            case "COMPLETAS": return "C";
            default: return "";
        }
    }

    private static Map<String, Target> inlineTargets(String path, String section) {
        Map<String, Target> targets = new LinkedHashMap<>();
        Matcher headings = INLINE_HEADING.matcher(section);
        while (headings.find()) {
            String key = inlineKey(headings.group(2));
            if (!key.isEmpty() && !targets.containsKey(key)) {
                targets.put(key, new Target(path, headings.group(1)));
            }
        }
        return targets;
    }

    static String scopeInlineProper(Context context, HoursVolume volume, String path,
                                    String fragment, String html) throws Exception {
        if (!"sanctoral".equals(volume.id) || fragment.isEmpty()) return html;
        Matcher headings = INLINE_HEADING.matcher(html);
        int start = -1;
        int end = html.length();
        while (headings.find()) {
            if (inlineKey(headings.group(2)).isEmpty()) continue;
            if (start >= 0) {
                end = headings.start();
                break;
            }
            if (fragment.equals(headings.group(1))) start = headings.start();
        }
        List<EpubTocEntry> toc = EpubUtils.tableOfContents(context, volume);
        if (start < 0) {
            for (int index = 0; index < toc.size(); index++) {
                EpubTocEntry entry = toc.get(index);
                if (path.equals(entry.filePath) && fragment.equals(entry.fragment)) {
                    return SaintOfficeRepository.saintSection(toc, index, entry, html);
                }
            }
            return html;
        }
        for (EpubTocEntry entry : toc) {
            if (!path.equals(entry.filePath) || entry.fragment == null || entry.fragment.isEmpty()) continue;
            Pattern anchor = Pattern.compile("(?is)<[^>]+\\b(?:id|name)=[\"']"
                    + Pattern.quote(entry.fragment) + "[\"'][^>]*>");
            Matcher next = anchor.matcher(html);
            if (next.find(start + 1) && next.start() > start) end = Math.min(end, next.start());
        }
        return html.substring(start, end);
    }

    private static Map<String, Target> legacyLinks(String sourcePath, String html)
            throws Exception {
        Map<String, Target> result = new LinkedHashMap<>();
        Matcher matcher = ANCHOR.matcher(html);
        while (matcher.find()) {
            String label = matcher.group(2).replaceAll("<[^>]+>", "")
                    .replace("&nbsp;", " ").trim().toUpperCase(Locale.ROOT)
                    .replace("[", "").replace("]", "").trim();
            if (!("O".equals(label) || "L".equals(label) || "M".equals(label)
                    || "V".equals(label) || "1V".equals(label)
                    || "2V".equals(label) || "IN".equals(label) || "C".equals(label))) {
                continue;
            }
            String href = matcher.group(1).trim();
            String[] parts = href.split("#", 2);
            URI base = new URI(null, null, sourcePath, null);
            String path = parts[0].isEmpty() ? sourcePath
                    : base.resolve(parts[0]).normalize().getPath();
            while (path.startsWith("/")) path = path.substring(1);
            String fragment = parts.length > 1 ? parts[1] : "";
            result.put(label, new Target(path, fragment));
            if ("1V".equals(label) && !result.containsKey("V")) {
                result.put("V", new Target(path, fragment));
            }
        }
        return result;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", " ").trim();
    }

    private static String read(File file) throws Exception {
        try (InputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static final class Target {
        final String path;
        final String fragment;

        Target(String path, String fragment) {
            this.path = path;
            this.fragment = fragment;
        }
    }
}
