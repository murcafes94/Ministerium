package com.fabri.ministerium

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

/** A source index describes the available editions. Ecuador's Ordo decides which can be used. */
object HoursPublishedPolicy {
    @JvmStatic
    fun eligible(day: JSONObject, events: List<LiturgicalEvent>): JSONObject? {
        val source = day.optJSONArray("options") ?: return null
        val options = (0 until source.length()).mapNotNull(source::optJSONObject)
        val primary = LiturgicalResolver.primaryEvent(events)
        val exact = primary?.let { event ->
            options.filter { matches(it, event) }.singleOrNull()
        }
        val main = options.singleOrNull { option ->
            val hours = option.optJSONObject("hours")
            hours != null && hours.keys().asSequence().any { hour ->
                val path = hours.optString(hour).substringAfterLast(':')
                path.substringAfter('/').substringBefore('/') == "day"
            }
        }
        val temporal = options.singleOrNull { option ->
            headings(option).any { it.startsWith("del propio del tiempo") }
        }
        val default = exact ?: if (primary?.requiresProperOffice() == true) null
            else temporal ?: main?.takeUnless(::declaresProper)
        default ?: return null
        val valid = JSONArray().put(default)
        if (primary?.requiresProperOffice() != true) {
            options.filter { it !== default }.forEach { option ->
                if (events.any { it.isOptionalMemorial && matches(option, it) }) valid.put(option)
            }
        }
        return JSONObject(day.toString()).put("options", valid)
    }

    private fun declaresProper(option: JSONObject): Boolean {
        return headings(option).any {
            it.startsWith("de la solemnidad") || it.startsWith("de la fiesta") ||
                it.startsWith("de la memoria")
        }
    }

    private fun headings(option: JSONObject): Sequence<String> =
        option.optString("title").lineSequence().filter(String::isNotBlank).take(8).map(::normalize)

    private fun matches(option: JSONObject, event: LiturgicalEvent): Boolean {
        val title = headings(option).joinToString(" ")
        val celebration = normalize(event.summary)
        return celebration.isNotEmpty() && " $title ".contains(" $celebration ")
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\b(?:bienaventurada|santisima) (?=virgen\\b)"), "").trim()
}
