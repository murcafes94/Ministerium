package com.fabri.ministerium

import android.content.Context
import android.text.Html
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Explicit remissions of the installed Advent edition; never a neighbouring day's fallback. */
object HoursLateAdvent {
    private fun plan(context: Context) = JSONObject(context.assets.open("semantic/hours-late-advent.json")
        .bufferedReader(Charsets.UTF_8).use { it.readText() })
    private val paragraphs = Regex("(?is)<p\\b[^>]*>.*?</p>")
    private val links = Regex("(?is)<a\\b[^>]*>.*?</a>")
    private fun plain(html: String) = Html.fromHtml(html).toString().replace('\u00a0', ' ')
        .replace(Regex("\\s+"), " ").trim()
    private fun body(html: String) = Regex("(?is)<body\\b[^>]*>(.*?)</body>")
        .find(html)?.groupValues?.get(1) ?: html
    private fun date(value: String): Calendar? = runCatching {
        Calendar.getInstance().apply { time = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            .apply { isLenient = false }.parse(value)!!; set(Calendar.HOUR_OF_DAY, 12) }
    }.getOrNull()

    @JvmStatic fun weekdayPath(context: Context, title: String): String =
        plan(context).getJSONObject("weekdays").optString(title)

    @JvmStatic fun targets(context: Context, path: String): Map<String, String> {
        val days = plan(context).getJSONObject("days")
        for (day in days.keys()) {
            val item = days.getJSONObject(day)
            if (item.optString("office") != path) continue
            return linkedMapOf("O" to item.getString("office"), "L" to item.getString("lauds"),
                "M" to item.getString("middle")).apply {
                if (item.has("vespers")) put("V", item.getString("vespers"))
            }
        }
        return emptyMap()
    }

    /** null means this source is outside the dated remissions handled here. */
    @JvmStatic fun document(context: Context, dateKey: String, volumeId: String, path: String,
                            fragment: String, title: String, hour: String): HoursNativeDocument? {
        val date = date(dateKey) ?: return null
        val day = date.get(Calendar.DAY_OF_MONTH)
        if (volumeId != "advent" || date.get(Calendar.MONTH) != Calendar.DECEMBER || day !in 17..24)
            return null
        val plan = plan(context)
        val proper = plan.getJSONObject("days").getJSONObject(day.toString())
        val root = EpubUtils.ensureExtracted(context, HoursRepository.find("advent"))
        val expected = proper.optString(if (hour in listOf("terce", "sext", "none")) "middle" else hour)
        val weekday = date.get(Calendar.DAY_OF_WEEK)
        // Sunday keeps its own office; its dated O-antiphon also belongs to I/II Vespers.
        val originalSunday = if (weekday == Calendar.SUNDAY) body(File(root, path).readText()) else ""
        if ((hour == "vespers" && day <= 23 &&
            (weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY)) ||
            (hour == "lauds" && weekday == Calendar.SUNDAY &&
                originalSunday.contains("La antífona del cántico evangélico se toma"))) {
            val datedFile = proper.getString(hour)
            val own = body(File(root, datedFile).readText())
            val ownParagraphs = paragraphs.findAll(own).toList()
            val start = ownParagraphs.single { plain(it.value) == "CÁNTICO EVANGÉLICO" }.range.first
            val end = ownParagraphs.first { it.range.first > start && plain(it.value) == "PRECES" }.range.first
            val gospel = HoursCanticleResolver.expand(own.substring(start, end), File(root, datedFile), root)
            val original = body(File(root, path).readText())
            val ps = paragraphs.findAll(original).toList()
            val insertion = ps.first { val t = plain(it.value)
                t == "CÁNTICO EVANGÉLICO" || t.startsWith("La antífona del cántico evangélico se toma") }.range.first
            val preces = ps.first { it.range.first > insertion && plain(it.value) == "PRECES" }.range.first
            return parse(root, path, title, fragment, "",
                removeNavigation(original.substring(0, insertion) + gospel + original.substring(preces)))
        }
        if (hour == "office" && weekday == Calendar.SUNDAY) {
            val ps = paragraphs.findAll(originalSunday).toList()
            val stop = ps.first { val t = plain(it.value)
                t == "PRIMERA LECTURA" || t == "Oración" || t.startsWith("V.") }.range.first
            val prayer = ps.last { plain(it.value) == "Oración" }.range.first
            var own = body(File(root, proper.getString("office")).readText())
                .replace(Regex("(?is)<h[1-6]\\b[^>]*>.*?</h[1-6]>"), "")
            own = selectReadingYear(own, date.get(Calendar.YEAR) % 2 == 0, day)
            val ownPrayer = paragraphs.findAll(own).last { plain(it.value) == "Oración" || plain(it.value).startsWith("Oremos:") }.range.first
            own = own.substring(0, ownPrayer)
            own = paragraphs.replace(own) { if (plain(it.value).startsWith("Si este día cae en domingo")) "" else it.value }
            val teDeum = HoursCanticleResolver.expand(
                "<p><a href=\"../Text/Section0002.html#filepos1500174\">Te Deum</a></p>", File(root, path), root)
            check(plain(teDeum).contains("alegres te cantamos")) { "Falta el Te Deum dominical" }
            return parse(root, path, title, fragment, "", removeNavigation(originalSunday.substring(0, stop)) +
                own + teDeum + originalSunday.substring(prayer))
        }
        if (weekday == Calendar.SUNDAY || expected.isEmpty() || expected != path) return null
        val names = arrayOf("", "DOMINGO", "LUNES", "MARTES", "MIÉRCOLES", "JUEVES", "VIERNES", "SÁBADO")
        val christmas = date.clone() as Calendar
        christmas.set(Calendar.DAY_OF_MONTH, 25)
        val advent = christmas.clone() as Calendar
        do { advent.add(Calendar.DATE, -1) } while (advent.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY)
        advent.add(Calendar.DATE, -21)
        var count = 0; val cursor = advent.clone() as Calendar
        while (cursor.before(date)) { cursor.add(Calendar.DATE, 1); count++ }
        val week = if (count / 7 + 1 == 3) "III" else "IV"
        val baseDay = plan.getJSONObject("weekdays").getString("${names[weekday]} $week")
        val navigation = CleanHoursAssets.navigation(context, "advent", baseDay)
        val nav = navigation[when (hour) { "office" -> "O"; "lauds" -> "L";
            "vespers" -> "V"; else -> "M" }] ?: error("Falta la remisión al salterio")
        var base = body(File(root, nav.path).readText(Charsets.UTF_8))
        base = removeNavigation(base)
        if (hour in listOf("terce", "sext", "none")) base = middlePsalmody(base, hour)
        if (day == 24 && hour == "lauds") {
            val ownAntiphons = paragraphs.findAll(File(root, path).readText()).map { plain(it.value) }
                .filter { it.startsWith("24 de diciembre: Ant.") }.toList()
            check(ownAntiphons.size == 3)
            base = paragraphs.replace(base) { p ->
                val n = Regex("^Ant\\. ([123])\\.").find(plain(p.value))?.groupValues?.get(1)?.toInt()
                if (n == null) p.value else "<p>${ownAntiphons[n - 1].substringAfter("24 de diciembre: ")}</p>"
            }
        }
        val baseDoc = parse(root, nav.path, title, "", "", base)
        check(baseDoc.blocks.any { it.type == HoursBlockType.HYMN }) { "Falta el himno" }
        check(baseDoc.blocks.any { it.type == HoursBlockType.PSALMODY }) { "Falta la salmodia" }
        var own = body(File(root, path).readText(Charsets.UTF_8))
        own = paragraphs.replace(own) { p ->
            val t = plain(p.value)
            if (t.startsWith("DÍA ") || t.startsWith("24 de diciembre: Ant.") ||
                t.startsWith("Los salmos y el cántico se toman") ||
                t.startsWith("Las antífonas y los salmos se toman")) "" else p.value
        }.replace(Regex("(?is)<h[1-6]\\b[^>]*>.*?</h[1-6]>"), "")
        if (hour == "office") {
            own = selectReadingYear(own, date.get(Calendar.YEAR) % 2 == 0, day)
            own = paragraphs.replace(own) { if (plain(it.value).startsWith("Si este día cae en domingo")) "" else it.value }
        }
        if (hour in listOf("terce", "sext", "none")) {
            own = HoursInlineMiddle.select(own, hourName(hour), File(root, path), root)
                ?: error("No se pudo aislar la hora intermedia")
            own = own.replace(Regex("(?is)<p[^>]*>\\s*(?:<[^>]+>)*LECTURA BREVE(?:</[^>]+>)*\\s*</p>"), "")
            val heading = paragraphs.findAll(own).firstOrNull { plain(it.value).startsWith(hourName(hour), true) }
            if (heading != null) own = own.replaceRange(heading.range,
                "<p>LECTURA BREVE ${plain(heading.value).substringAfter(' ')}</p>")
        }
        val ownDoc = parse(root, path, title, "", "", own)
        check(ownDoc.blocks.any { it.type == HoursBlockType.PRAYER }) { "Falta la oración propia" }
        if (hour == "office") {
            check(ownDoc.blocks.count { it.type == HoursBlockType.FIRST_READING } == 1)
            check(ownDoc.blocks.count { it.type == HoursBlockType.SECOND_READING } == 1)
            check(ownDoc.blocks.count { it.type == HoursBlockType.RESPONSORY } == 2)
        } else check(ownDoc.blocks.any { it.type == HoursBlockType.READING }) { "Falta la lectura breve" }
        // Weekday sources in this edition contain hymn + psalmody only. Own begins after these.
        return HoursNativeDocument(title, baseDoc.blocks + ownDoc.blocks.filterNot {
            it.type == HoursBlockType.HEADING && it.body.isBlank()
        })
    }

    private fun hourName(hour: String) = when (hour) { "terce" -> "Tercia"; "sext" -> "Sexta"; else -> "Nona" }
    private fun removeNavigation(html: String) = paragraphs.replace(html) {
        if (plain(it.value).matches(Regex("(?:1[7-9]|2[0-4])(?:\\s+(?:1[7-9]|2[0-4]))*"))) "" else it.value
    }
    private fun middlePsalmody(html: String, hour: String): String {
        val wanted = hourName(hour)
        return paragraphs.replace(html) { p ->
            val pieces = Regex("(?i)<br\\b[^>]*>").split(p.value.substringAfter('>').substringBeforeLast("</p>"))
            if (pieces.any { plain(it).matches(Regex("(?i)^(Tercia|Sexta|Nona):.*")) }) {
                "<p>" + pieces.filter { val t = plain(it)
                    !t.matches(Regex("(?i)^(Tercia|Sexta|Nona):.*")) || t.startsWith("$wanted:", true)
                }.joinToString("<br/>") + "</p>"
            } else if (links.findAll(p.value).map { plain(it.value) }.toList() == listOf("Tercia", "Sexta", "Nona")) {
                "<p>" + links.findAll(p.value).single { plain(it.value).equals(wanted, true) }.value + "</p>"
            } else p.value
        }
    }
    private fun selectReadingYear(html: String, even: Boolean, day: Int): String {
        var content = html
        // This source lost the opening metadata of December 21; restore only the verified
        // reference/versicle (PDF I p.189), retaining the source's biblical text and edition.
        if (day == 21) {
            val office = paragraphs.find(content) ?: error("Sin encabezado de oficio")
            content = content.substring(0, office.range.last + 1) +
                "<p>V. Señor, Dios nuestro, restáuranos.<br/>R. Haz brillar tu rostro sobre nosotros y sálvanos.</p>" +
                "<p>PRIMERA LECTURA</p><p>Año I:</p><p>Del libro del profeta Isaías 42, 10-25</p>" +
                content.substring(office.range.last + 1)
        }
        val ps = paragraphs.findAll(content).toList()
        val first = ps.single { plain(it.value) == "Año I:" }.range.first
        val second = ps.single { plain(it.value) == "Año II:" }.range.first
        val patristic = ps.single { plain(it.value) == "SEGUNDA LECTURA" }.range.first
        return content.substring(0, first) + (if (even) content.substring(second, patristic)
            else content.substring(first, second)) + content.substring(patristic)
    }
    private fun parse(root: File, path: String, title: String, fragment: String, scroll: String,
                      override: String? = null): HoursNativeDocument {
        val file = File(root, path)
        var gospel = false
        val semantic = paragraphs.replace(override ?: file.readText(Charsets.UTF_8)) { p ->
            val t = plain(p.value)
            when {
                t == "CÁNTICO EVANGÉLICO" -> { gospel = true; p.value }
                gospel && t.startsWith("Ant.") -> {
                    gospel = false
                    "<p>Antífona del cántico evangélico: " + p.value.substringAfter('>').substringBeforeLast("</p>") + "</p>"
                }
                t.startsWith("Oremos:") -> "<p>Oración</p><p>" +
                    p.value.substringAfter('>').substringBeforeLast("</p>").substringAfter(":") + "</p>"
                else -> p.value
            }
        }
        val html = HoursCanticleResolver.expand(semantic, file, root)
        return HoursV5DocumentParser.parse(title, html, fragment, scroll, file, root)
    }
}
