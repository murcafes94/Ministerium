package com.fabri.ministerium

import java.util.Locale

/** The Lenten volume places several Hours in a single file, often without an office id. */
internal object HoursLent {
    private val paragraph = Regex("(?is)<p\\b[^>]*>.*?</p>")
    private val tags = Regex("<[^>]*>")
    private val spaces = Regex("[\\s\\u00a0]+")
    private val headings = setOf("I VÍSPERAS", "OFICIO DE LECTURA", "OFICIO DE LECTURAS",
        "LAUDES", "HORA INTERMEDIA", "VÍSPERAS", "II VÍSPERAS", "COMPLETAS")

    private fun label(text: String) = tags.replace(text, "").replace("&nbsp;", " ")
        .replace(spaces, " ").trim().uppercase(Locale.ROOT)

    /** A heading and Lauds in the same page are required, never a neighbouring file. */
    @JvmStatic fun office(html: String, year: Int): String? {
        val ps = paragraph.findAll(html).map { it.range.first to label(it.value) }.toList()
        val start = ps.singleOrNull { it.second == "OFICIO DE LECTURA" || it.second == "OFICIO DE LECTURAS" }
            ?.first ?: return null
        val end = ps.firstOrNull { it.first > start && it.second in headings } ?: return null
        if (end.second != "LAUDES") return null
        val section = ps.filter { it.first in start until end.first }
        fun at(name: String) = section.singleOrNull { it.second == name }?.first
        val first = at("PRIMERA LECTURA") ?: return null
        val second = at("SEGUNDA LECTURA") ?: return null
        fun paired(from: Int, to: Int) = section.any {
            it.first in from until to && it.second.startsWith("RESPONSORIO")
        }
        if (second <= first || !paired(second, end.first)) return null
        if (section.none { it.second.startsWith("AÑO I") }) {
            return html.substring(start, end.first).takeIf { paired(first, second) }
        }
        val odd = at("AÑO I:") ?: return null
        val even = at("AÑO II:") ?: return null
        if (year <= 0 || odd <= first || even <= odd || second <= even ||
            !paired(odd, even) || !paired(even, second)) return null
        // Tomo II, Ordinario. The response belongs to its biblical reading.
        val reading = if (year % 2 == 0) html.substring(even, second) else html.substring(odd, even)
        return html.substring(start, odd) + reading + html.substring(second, end.first)
    }

    fun hour(html: String, fragment: String): String {
        if (fragment.isBlank()) return html
        val anchor = Regex("""(?i)\b(?:id|name)=["']""" + Regex.escape(fragment) + """["']""")
        val sections = paragraph.findAll(html).filter { label(it.value) in headings }.toList()
        val index = sections.indexOfFirst { anchor.containsMatchIn(it.value) }
        if (index < 0) return html
        return html.substring(sections[index].range.first, sections.getOrNull(index + 1)?.range?.first ?: html.length)
    }
}
