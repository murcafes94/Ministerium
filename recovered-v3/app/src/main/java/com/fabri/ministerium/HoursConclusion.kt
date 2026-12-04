package com.fabri.ministerium

import android.content.Context
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

/** Conclusions for Hours celebrated separately. The concluding prayer belongs to the form. */
object HoursConclusion {
    private const val prefix = "horas.conclusiones."
    private val typography = Regex("[^\\p{L}\\p{N}]+")
    private val markings = Regex("(?im)^\\s*(?:[VR]\\.|[℣℟]\\.?)\\s*")

    @JvmStatic
    fun supports(hour: String) = hour == "lauds" || hour == "vespers" || hour == "compline"

    @JvmStatic
    fun formulas(context: Context, hour: String, mode: LiturgyPreferences.Mode): List<HoursBlock> {
        val wanted = when {
            hour == "compline" -> listOf("completas")
            !supports(hour) -> return emptyList()
            mode == LiturgyPreferences.Mode.ORDAINED ->
                listOf("saludo-ministro", "bendicion-ministro", "despedida-ministro")
            else -> listOf("laudes-visperas")
        }
        return context.assets.open("ministerium-tex/conclusiones.json")
            .bufferedReader(Charsets.UTF_8).use { reader ->
                val units = JSONObject(reader.readText()).getJSONArray("units")
                wanted.map { suffix ->
                    val id = prefix + suffix
                    val unit = (0 until units.length()).map { units.getJSONObject(it) }
                        .single { it.getString("id") == id }
                    val type = when (unit.getString("kind")) {
                        "saludo" -> HoursBlockType.GREETING
                        "despedida" -> HoursBlockType.DISMISSAL
                        "bendicion" -> HoursBlockType.BLESSING
                        else -> error("Tipo conclusivo sin identificar")
                    }
                    HoursBlock(type, "", unit.getString("body"), id)
                }
            }
    }

    @JvmStatic
    fun apply(context: Context, document: HoursNativeDocument, hour: String,
              mode: LiturgyPreferences.Mode): HoursNativeDocument {
        if (!supports(hour)) return document
        val index = document.blocks.indexOfLast { it.type == HoursBlockType.PRAYER }
        if (index < 0) return document
        val choices = formulas(context, hour, mode)
        val known = (choices + formulas(context, hour, LiturgyPreferences.Mode.ORDAINED) +
            formulas(context, hour, LiturgyPreferences.Mode.INDIVIDUAL)).distinctBy { it.sectionId }
        val result = document.blocks.toMutableList()

        // The dated editorial pilot can put the prayer and ending in a single block.
        val prayer = result[index]
        val lines = prayer.body.split(Regex("\\n\\s*\\n"))
        var split = lines.indexOfFirst { line ->
            known.any { canonical(it.body) == canonical(line) }
        }
        if (split >= 0) {
            if (split > 0 && canonical(lines[split - 1]) == "conclusion") split--
            if (lines.drop(split).all { line -> canonical(line) == "conclusion" ||
                    known.any { canonical(it.body) == canonical(line) } }) {
                result[index] = prayer.copy(body = lines.take(split).joinToString("\n\n"))
            } else return document
        }

        val already = result.indices.filter { it > index }.firstOrNull { i ->
            known.any { canonical(it.body) == canonical(result[i].body) }
        }
        if (already != null) {
            var start = already
            if (start > index + 1 && canonical(result[start - 1].title) in setOf("conclusion", "bendicion")) start--
            // Refuse to replace part of an editorial ending with an unknown rubric or variant.
            if (result.subList(index + 1, start).any { block ->
                val heading = canonical(block.title)
                val text = canonical(block.body)
                heading in setOf("conclusion", "bendicion", "despedida") ||
                    text.startsWith("el senor este con") || text.startsWith("la bendicion de dios")
            }) return document
            var end = already
            while (end < result.size && known.any { canonical(it.body) == canonical(result[end].body) }) end++
            if (hour != "compline" && end != result.size) return document
            result.subList(start, end).clear()
            result.addAll(start, choices)
        } else if (hour == "compline") {
            val marian = (index + 1 until result.size).firstOrNull { i ->
                canonical(result[i].title).startsWith("antifona final")
            } ?: return document
            if (result.subList(index + 1, marian).any { block ->
                val label = canonical(block.title + " " + block.body)
                label.contains("bendicion") || label.contains("noche tranquila")
            }) return document
            result.addAll(marian, choices)
        } else {
            if (result.drop(index + 1).any { block ->
                val text = canonical(block.title + " " + block.body)
                text.contains("conclusion") || text.contains("bendiga") ||
                    text.contains("este con") || text.contains("ir en paz")
            }) return document
            result.addAll(choices)
        }
        return document.copy(blocks = result)
    }

    private fun canonical(value: String): String = typography.replace(
        Normalizer.normalize(markings.replace(value, ""), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT), " ").trim()
}
