package com.fabri.ministerium

import android.text.Html
import java.io.File
import java.net.URI
import java.util.Locale

/** Isolates one Hour when the proper prints the three daytime forms together. */
internal object HoursInlineMiddle {
    private val hours = setOf("TERCIA", "SEXTA", "NONA")
    private val p = Regex("(?is)<p\\b[^>]*>(.*?)</p>")
    private val breaks = Regex("(?i)<br\\b[^>]*>")
    private val hourBeginning = Regex("^(TERCIA|SEXTA|NONA)(?:\\s+.*)?$")
    private val antiphonBeginning = Regex("^(TERCIA|SEXTA|NONA)\\s*:")
    private val link = Regex("(?is)<a\\b[^>]*\\bhref=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>")
    private val endSection = Regex("(?is)</body\\s*>|<(?:p|h[1-6])\\b[^>]*\\sid=[\"']")
    private val psalm = Regex("(?i)^Salmo\\s+\\d+(?:\\s|$)")
    private val series = Regex("(?i)^Serie\\s+[IVX]+$")
    private val missingPsalmody = "<p>Salmodia complementaria no disponible en la biblioteca local.</p>"

    fun select(scoped: String, requested: String?, source: File, root: File): String? {
        val wanted = requested?.uppercase(Locale.ROOT)?.takeIf { it in hours } ?: return null
        val paragraphs = p.findAll(scoped).toList()
        val heading = paragraphs.firstOrNull() ?: return null
        if (!plain(heading.value).equals("HORA INTERMEDIA", ignoreCase = true)) return null

        // The Christmas book repeats each antiphon immediately before its reading.
        // A bare search for "Sexta" would start at the hymn index and expose all three.
        val readings = paragraphs.indices.filter { plain(paragraphs[it].value).startsWith("LECTURA BREVE", true) }
        if (readings.size == 3 && readings.all { it > 0 }) {
            val endings = readings.map { paragraphs[it - 1] }
            val labels = endings.map { antiphonBeginning.find(plain(it.value).uppercase(Locale.ROOT))?.groupValues?.get(1) }
            if (labels == listOf("TERCIA", "SEXTA", "NONA")) {
                val index = labels.indexOf(wanted)
                val shared = scoped.substring(0, endings.first().range.first)
                val closing = plain(endings[index].value)
                val opening = p.findAll(shared).flatMap { breaks.split(it.groupValues[1]).asSequence() }
                    .map(::plain).filter { it == closing }.count()
                check(opening == 1) { "No se pudo comprobar la antífona de la hora intermedia." }
                val selected = scoped.substring(endings[index].range.first,
                    endings.getOrNull(index + 1)?.range?.first ?: scoped.length)
                check(prayerStart(selected) != null) { "Falta la oración de la hora intermedia." }
                return p.replace(shared) { item ->
                    val names = link.findAll(item.value).map { plain(it.groupValues[2]).uppercase(Locale.ROOT) }.toList()
                    if (names == listOf("TERCIA", "SEXTA", "NONA")) {
                        val href = requireNotNull(matchingLink(item.value, wanted))
                        hymnSection(source, root, href, wanted)
                    } else keepAntiphon(item, wanted)
                } + selected
            }
        }

        // The source either prints three headings or gives each reading a reference
        // prefixed with its Hour. Colon prefixes in the salmodia are not headings.
        val starts = paragraphs.drop(1).mapNotNull { item ->
            val text = plain(item.value)
            val marker = hourBeginning.matchEntire(text.uppercase(Locale.ROOT)) ?: return@mapNotNull null
            // Readings with a citation have a digit; a bare Hour heading does not.
            val hour = marker.groupValues[1]
            if (text.equals(hour, true) || text.any(Char::isDigit)) hour to item else null
        }
        if (starts.map { it.first } != listOf("TERCIA", "SEXTA", "NONA")) return null
        val selected = starts.indexOfFirst { it.first == wanted }
        val boundaries = starts.map { it.second.range.first } + scoped.length
        val sections = starts.indices.map { scoped.substring(boundaries[it], boundaries[it + 1]) }
        var shared = scoped.substring(0, boundaries.first())
        var section = sections[selected]

        val sharedPrayer = if (sections.dropLast(1).none { prayerStart(it) != null }) {
            prayerStart(sections.last())?.let { sections.last().substring(it) }
        } else null
        if (selected != sections.lastIndex && prayerStart(section) == null && sharedPrayer != null) {
            section += sharedPrayer
        }

        shared = p.replace(shared) { item -> keepAntiphon(item, wanted) }
        val instruction = p.findAll(shared).firstOrNull { item ->
            plain(item.value).contains("salmodia complementaria", ignoreCase = true)
        }
        if (instruction != null) {
            val href = matchingLink(instruction.value, "salmodia complementaria")
            val supplement = href?.let { supplementalPsalmody(source, root, it, wanted) } ?: missingPsalmody
            val reading = p.findAll(section).firstOrNull { plain(it.value).startsWith("LECTURA BREVE", true) }
            if (reading == null) {
                val sharedReading = p.findAll(shared).firstOrNull { plain(it.value).startsWith("LECTURA BREVE", true) }
                val index = sharedReading?.range?.first ?: shared.length
                shared = shared.substring(0, index) + supplement + shared.substring(index)
            } else {
                // In this layout the proper antiphon is printed under each Hour.
                section = section.substring(0, reading.range.first) + supplement + section.substring(reading.range.first)
            }
        }
        return shared + section
    }

    /** Keep the rubrics and alternatives inside this hour's own hymn group. */
    private fun hymnSection(source: File, root: File, href: String, wanted: String): String {
        val target = source.toURI().resolve(href)
        require(target.scheme == "file" && target.authority == null && target.query == null)
        val file = File(URI("file", null, target.path, null)).canonicalFile
        require(file.path.startsWith(root.canonicalPath + File.separator))
        val html = file.readText(Charsets.UTF_8)
        val heading = requireNotNull(anchoredHeading(html, requireNotNull(target.fragment)))
        require(plain(heading.value).equals(wanted, true))
        val start = heading.range.last + 1
        val end = requireNotNull(endSection.find(html, start)).range.first
        return html.substring(start, end).also { require(p.containsMatchIn(it)) }
    }

    private fun keepAntiphon(item: MatchResult, wanted: String): String {
        val pieces = breaks.split(item.groupValues[1])
        val labeled = pieces.map { antiphonBeginning.find(plain(it).uppercase(Locale.ROOT))?.groupValues?.get(1) }
        if (labeled.all { it == null }) return item.value
        val opening = item.value.substringBefore('>') + ">"
        return pieces.mapIndexedNotNull { index, part ->
            if (labeled[index] == null || labeled[index] == wanted) part else null
        }.takeIf { it.isNotEmpty() }?.joinToString("<br/>", opening, "</p>").orEmpty()
    }

    private fun prayerStart(section: String): Int? = p.findAll(section).firstOrNull {
        val text = plain(it.value)
        text.startsWith("Oremos:", true) || text.equals("Oración", true) ||
            text.startsWith("La oración conclusiva", true)
    }?.range?.first

    private fun matchingLink(html: String, name: String): String? = link.findAll(html)
        .singleOrNull { plain(it.groupValues[2]).equals(name, true) }?.groupValues?.get(1)

    private fun supplementalPsalmody(source: File, root: File, href: String, wanted: String): String? = runCatching {
        val target = source.toURI().resolve(href)
        val fragment = target.fragment ?: return null
        if (target.scheme != "file") return null
        val file = File(URI("file", null, target.path, null)).canonicalFile
        if (!file.path.startsWith(root.canonicalPath + File.separator)) return null
        val html = file.readText(Charsets.UTF_8)
        val index = anchoredHeading(html, fragment) ?: return null
        if (!plain(index.value).equals("SALMODIA COMPLEMENTARIA", true)) return null
        val indexEnd = endSection.find(html, index.range.last + 1)?.range?.first ?: return null
        val hourHref = matchingLink(html.substring(index.range.last + 1, indexEnd), wanted) ?: return null
        val hourTarget = file.toURI().resolve(hourHref)
        if (hourTarget.path != file.toURI().path) return null
        val hour = anchoredHeading(html, hourTarget.fragment ?: return null) ?: return null
        if (!plain(hour.value).equals("SALMODIA PARA $wanted", true)) return null
        val end = endSection.find(html, hour.range.last + 1)?.range?.first ?: return null
        val paragraphs = p.findAll(html.substring(hour.range.last + 1, end))
            .takeWhile { !series.matches(plain(it.value)) }
            .map { it.value }.toList()
        if (paragraphs.count { psalm.containsMatchIn(plain(it)) } != 3) return null
        paragraphs.joinToString("\n")
    }.getOrNull()

    private fun anchoredHeading(html: String, fragment: String): MatchResult? =
        Regex("(?is)<(?:p|h[1-6])\\b[^>]*\\sid=[\"']${Regex.escape(fragment)}[\"'][^>]*>.*?</(?:p|h[1-6])>")
            .findAll(html).singleOrNull()

    @Suppress("DEPRECATION")
    private fun plain(html: String): String = Html.fromHtml(html).toString()
        .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
}
