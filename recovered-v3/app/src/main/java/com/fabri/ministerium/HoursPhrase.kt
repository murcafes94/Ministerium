package com.fabri.ministerium

import java.util.Locale

/** Offsets are relative to the original block, including its paragraph breaks. */
object HoursPhrase {
    enum class Role { RUBRIC, COMMON_RESPONSE, SUNG_RESPONSE, FINAL_RESPONSE, INVITATION,
        PETITION, PETITION_CONTINUATION, LORDS_PRAYER_INTRO, LORDS_PRAYER, CONCLUDING_PRAYER, SENTENCE }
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

    private val sourceParagraph = Regex("""(?is)<p\b[^>]*class=["'](respuesta|bot|lef)["'][^>]*>(.*?)</p>""")
    fun key(text: String): String = text.trim().replace(Regex("\\s+"), " ")
    @Suppress("DEPRECATION")
    fun editorialRoles(html: String): Map<String, Role> = sourceParagraph.findAll(html).map { match ->
        val role = when (match.groupValues[1].lowercase(Locale.ROOT)) {
            "respuesta" -> Role.COMMON_RESPONSE
            "bot" -> Role.PETITION
            else -> Role.PETITION_CONTINUATION
        }
        key(android.text.Html.fromHtml(match.groupValues[2]).toString()) to role
    }.groupBy({ it.first }, { it.second }).mapNotNull { (text, values) ->
        values.distinct().singleOrNull()?.let { text to it }
    }.toMap()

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
