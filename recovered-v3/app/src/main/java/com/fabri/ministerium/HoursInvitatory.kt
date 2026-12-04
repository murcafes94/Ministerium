package com.fabri.ministerium

import android.content.Context
import android.text.Html
import org.json.JSONObject

/** A dated antiphon and a single psalm selected from the local ordinary. */
internal object HoursInvitatory {
    private val psalms = listOf(94, 99, 66, 23)
    private val antiphonMark = Regex("^Ant\\.?\\s+", RegexOption.IGNORE_CASE)
    private val paragraph = Regex("(?is)<p(?:\\s[^>]*)?>.*?</p>")
    private val beforeDawn = Regex("(?i)Señor,? abre mis labios")
    private val ordinaryOpening = Regex("(?i)Dios mío,? ven en mi auxilio")
    private val psalmNumber = Regex("(?mi)^\\s*Salmo\\s+(94|99|66|23)\\b")

    data class Form(val invocation: String, val antiphon: String, val corpus: JSONObject) {
        fun choices(lauds: HoursNativeDocument? = null): List<Int> {
            val all = lauds?.blocks.orEmpty()
            val hymn = all.indexOfFirst { it.type == HoursBlockType.HYMN }
            val occupied = all.drop(if (hymn >= 0) hymn + 1 else 0).flatMap { block ->
                psalmNumber.findAll(block.title + "\n" + block.body).map { it.groupValues[1].toInt() }.toList()
            }
            return psalms.filter { it == 94 || it !in occupied }
        }

        fun blocks(number: Int, repeat: Boolean): List<HoursBlock> {
            val psalm = corpus.getJSONObject("psalms").getJSONObject(number.toString())
            val id = psalm.getString("id")
            val groups = psalm.getJSONArray("stanzas")
            val ant = HoursBlock(HoursBlockType.ANTIPHON, "", antiphon)
            return buildList {
                add(HoursBlock(HoursBlockType.TEXT, "", invocation, "horas.invitatorio.invocacion"))
                add(ant)
                add(HoursBlock(HoursBlockType.PSALMODY, psalm.getString("title"), "", id))
                add(HoursBlock(HoursBlockType.HEADING, psalm.getString("subtitle"), ""))
                add(HoursBlock(HoursBlockType.REFERENCE, "", psalm.getString("reference"), "$id.sentencia"))
                for (i in 0 until groups.length()) {
                    add(HoursBlock(HoursBlockType.TEXT, "", groups.getString(i), "$id.estrofa.$i"))
                    if (repeat && i < groups.length() - 1) add(ant)
                }
                add(HoursBlock(HoursBlockType.TEXT, "", corpus.getString("doxology"), "horas.invitatorio.doxologia"))
                add(ant)
            }
        }
    }

    private fun corpus(context: Context): JSONObject =
        context.assets.open("ministerium-tex/invitatorio.json").bufferedReader().use { JSONObject(it.readText()) }

    fun form(context: Context, antiphon: String): Form {
        val corpus = corpus(context)
        return Form(corpus.getJSONObject("forms").getJSONObject("adviento-antes-del-17")
            .getString("invocation"), antiphon, corpus)
    }

    fun advent(context: Context, date: String): Form {
        require(date.matches(Regex("\\d{4}-12-\\d{2}")) || date.matches(Regex("\\d{4}-11-\\d{2}")))
        val key = if (date.takeLast(5) >= "12-17") "adviento-desde-el-17" else "adviento-antes-del-17"
        val corpus = corpus(context)
        val selected = corpus.getJSONObject("forms").getJSONObject(key)
        return Form(selected.getString("invocation"), selected.getString("antiphon"), corpus)
    }

    fun datedAntiphon(document: HoursNativeDocument): String? =
        document.blocks.asSequence().filter { it.type == HoursBlockType.ANTIPHON }
            .map { cleanAntiphon(it.body.lineSequence().firstOrNull().orEmpty()) }
            .firstOrNull { it.isNotBlank() }

    @Suppress("DEPRECATION")
    fun localAntiphon(html: String, fragment: String): String? {
        val anchor = fragment.takeIf { it.isNotBlank() }?.let {
            Regex("(?i)(?:id|name)=[\"']${Regex.escape(it)}[\"']").find(html)?.range?.first
        }
        val entries = paragraph.findAll(html).map { match ->
            match.range to Html.fromHtml(match.value).toString()
                .replace('\u00a0', ' ').replace(Regex("\\s+"), " ").trim()
        }.toList()
        val starts = entries.indices.filter { beforeDawn.containsMatchIn(entries[it].second) }
        val relevant = if (anchor == null) starts else {
            val following = starts.firstOrNull { entries[it].first.last >= anchor || entries[it].first.first >= anchor }
            if (following != null) listOf(following) else emptyList()
        }
        val index = relevant.singleOrNull() ?: return null
        val candidates = entries.drop(index + 1).take(5).map { it.second }
            .takeWhile { it.isNotEmpty() && !beforeDawn.containsMatchIn(it) }
        candidates.firstOrNull { antiphonMark.containsMatchIn(it) }?.let { return cleanAntiphon(it) }
        val instruction = candidates.indexOfFirst { it.contains("antífona:", ignoreCase = true) }
        return candidates.getOrNull(instruction + 1)?.takeIf {
            instruction >= 0 && it.isNotBlank() && !it.startsWith("Salmo ", true)
        }?.let(::cleanAntiphon)
    }

    private fun cleanAntiphon(text: String): String = text.trim().replaceFirst(antiphonMark, "").trim()

    fun ordinaryOpeningFrom(document: HoursNativeDocument): List<HoursBlock> {
        val leading = document.blocks.takeWhile { it.type != HoursBlockType.HYMN }
        val opening = leading.indexOfFirst { ordinaryOpening.containsMatchIn(it.body) }
        return if (opening < 0) emptyList() else leading.drop(opening)
    }

    fun withoutOpening(document: HoursNativeDocument): HoursNativeDocument =
        selectOpening(document, true, emptyList())

    fun selectOpening(document: HoursNativeDocument, firstHour: Boolean,
                      documentedOrdinary: List<HoursBlock>): HoursNativeDocument {
        val hymn = document.blocks.indexOfFirst { it.type == HoursBlockType.HYMN }
        if (hymn <= 0) return document
        val leading = document.blocks.take(hymn)
        val opening = leading.indexOfFirst {
            val text = it.title + "\n" + it.body
            ordinaryOpening.containsMatchIn(text) || beforeDawn.containsMatchIn(text)
        }
        if (opening < 0) return document
        if (!firstHour && leading.none { beforeDawn.containsMatchIn(it.body) }) return document
        val headings = leading.take(opening).filter {
            it.type == HoursBlockType.HEADING && !it.title.contains("Invitatorio", true)
        }
        val prefix = if (firstHour) emptyList() else ordinaryOpeningFrom(document).ifEmpty { documentedOrdinary }
        return document.copy(blocks = headings + prefix + document.blocks.drop(hymn))
    }
}
