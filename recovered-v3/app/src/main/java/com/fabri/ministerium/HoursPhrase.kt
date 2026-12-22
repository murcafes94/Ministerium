package com.fabri.ministerium

import java.util.Locale

/** Offsets are relative to the original block, including its paragraph breaks. */
object HoursPhrase {
    enum class Role { RUBRIC, COMMON_RESPONSE, SUNG_RESPONSE, FINAL_RESPONSE, INVITATION,
        PETITION, PETITION_CONTINUATION, LORDS_PRAYER_INTRO, LORDS_PRAYER, CONCLUDING_PRAYER, SENTENCE, PSALM_TITLE }
    data class Part(val start: Int, val end: Int, val role: Role)

    private val freeIntentions = setOf(
        "se pueden añadir algunas intenciones libres",
        "se pueden añadir más oraciones",
        "se pueden añadir otras intenciones",
        "se pueden añadir intenciones libres",
        "se pueden añadir otras intenciones libres",
        "se pueden añadir algunas peticiones libres"
    )
    private val responsePrefixes = listOf("r. ", "℟. ", "℟ ", "(r ", "(r. ", "(℟. ")
    private val apocalypse = Regex("(?m)^\\s*Aleluya[.!]\\s*\\n[^\\n]+\\n(?:[ (]*[R℟][.) ]*)Aleluya[.!]")

    private val sourceParagraph = Regex("""(?is)<p\b([^>]*)>(.*?)</p>""")
    fun key(text: String): String = text.replace('\u00a0', ' ').trim().replace(Regex("\\s+"), " ")
    @Suppress("DEPRECATION")
    fun editorialRoles(html: String): Map<String, Role> {
        var afterPsalmTitle = false
        val marked = mutableListOf<Pair<String, Role>>()
        for (match in sourceParagraph.findAll(html)) {
            val attributes = match.groupValues[1]
            val content = match.groupValues[2]
            val text = key(android.text.Html.fromHtml(content).toString())
            val css = Regex("""class=["']([^"']+)["']""").find(attributes)?.groupValues?.get(1)
                .orEmpty().split(Regex("\\s+"))
            val sourceClasses = Regex("""class=["']([^"']+)["']""").findAll(match.value)
                .flatMap { it.groupValues[1].split(Regex("\\s+")).asSequence() }.toSet()
            val leadingRed = Regex("""(?is)^\s*<span\b[^>]*(?:class=["'][^"']*rojo|style=["'][^"']*(?:rgb\(255,\s*0,\s*0\)|#ff0000|color:\s*red))[^>]*>(.*?)</span>""")
                .find(content)?.groupValues?.get(1)?.let { key(android.text.Html.fromHtml(it).toString()) }.orEmpty()
            val sourceTitle = text.startsWith("Salmo ", true) || text.startsWith("Cántico ", true)
            val role = when {
                sourceTitle || (afterPsalmTitle && text.length < 150 && text == text.uppercase(Locale.ROOT)) -> Role.PSALM_TITLE
                "respuesta" in css -> Role.COMMON_RESPONSE
                "bot" in css -> Role.PETITION
                "lef" in css -> Role.PETITION_CONTINUATION
                afterPsalmTitle && ("cita" in css || ("peq" in sourceClasses && "italic" in sourceClasses)) -> Role.SENTENCE
                leadingRed.length > 12 && !text.startsWith("Ant.", true) -> Role.RUBRIC
                else -> null
            }
            if (role != null) marked += text to role
            if (text.startsWith("Salmo ", true) || text.startsWith("Cántico ", true)) {
                val lines = android.text.Html.fromHtml(content).toString().lines().map { key(it) }.filter { it.isNotBlank() }
                lines.firstOrNull()?.let { marked += it to Role.PSALM_TITLE }
                lines.drop(1).filter { it.length < 150 && it == it.uppercase(Locale.ROOT) }
                    .forEach { marked += it to Role.PSALM_TITLE }
            }
            val title = text.startsWith("Salmo ", true) || text.startsWith("Cántico ", true)
            // Only editorial small italic text immediately following a psalm/canticle
            // heading is a sentence. Italic rubrics elsewhere keep their own role.
            afterPsalmTitle = title || (afterPsalmTitle && text.isNotBlank() &&
                text == text.uppercase(Locale.ROOT) && text.length < 150)
        }
        return marked.groupBy({ it.first }, { it.second }).mapNotNull { (text, values) ->
            values.distinct().singleOrNull()?.let { text to it }
        }.toMap()
    }

    fun roles(body: String, type: HoursBlockType): List<Part> {
        val result = mutableListOf<Part>()
        val sungStanza = apocalypse.containsMatchIn(body)
        var offset = 0
        var paragraphStart = true
        body.split('\n').forEachIndexed { index, raw ->
            val value = raw.trim().lowercase(Locale.ROOT)
            val bare = value.trimEnd('.', ';', ':', ')').trimStart('(')
            val role = when {
                bare in freeIntentions || value.startsWith("el cántico siguiente se dice con todos los") -> Role.RUBRIC
                sungStanza && responsePrefixes.any(value::startsWith) && "aleluya, aleluya" in value -> Role.FINAL_RESPONSE
                sungStanza && responsePrefixes.any(value::startsWith) && "aleluya" in value -> Role.SUNG_RESPONSE
                value.startsWith("padre nuestro que estás") || value == "padre nuestro" -> Role.LORDS_PRAYER
                type == HoursBlockType.INTERCESSIONS && "padre nuestro" in value -> Role.LORDS_PRAYER_INTRO
                type == HoursBlockType.INTERCESSIONS && responsePrefixes.any(value::startsWith) -> Role.COMMON_RESPONSE
                type == HoursBlockType.INTERCESSIONS && index == 0 && value.endsWith(':') -> Role.INVITATION
                type == HoursBlockType.INTERCESSIONS && paragraphStart && value.startsWith("–") -> Role.PETITION
                type == HoursBlockType.INTERCESSIONS && !paragraphStart && value.startsWith("+") -> Role.PETITION_CONTINUATION
                type == HoursBlockType.REFERENCE -> Role.SENTENCE
                type == HoursBlockType.PRAYER -> Role.CONCLUDING_PRAYER
                else -> null
            }
            if (role != null && raw.isNotBlank()) result += Part(offset, offset + raw.length, role)
            paragraphStart = raw.isBlank()
            offset += raw.length + 1
        }
        val malformed = "(R Aleluya."
        var from = body.indexOf(malformed)
        while (from >= 0) {
            result.removeAll { it.role == Role.SUNG_RESPONSE && from in it.start until it.end }
            result += Part(from, from + malformed.length, Role.SUNG_RESPONSE)
            from = body.indexOf(malformed, from + malformed.length)
        }
        return result
    }
}
