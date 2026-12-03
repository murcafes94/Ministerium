package com.fabri.ministerium

import android.text.Html
import java.io.File
import java.net.URI
import java.text.Normalizer

data class HoursHymn(val title: String, val text: String)

internal object HoursHymnLinks {
    private val heading = Regex("(?is)<p\\b[^>]*>(?:(?!</p>).)*</p>")
    private val link = Regex("(?is)<a\\b[^>]*\\bhref=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>")
    private val gap = Regex("(?is)<br\\b[^>]*>|<[^>]+>|&nbsp;|[\\s,;·/]+")
    private val stanza = Regex("(?is)<p\\b[^>]*>(.*?)</p>")
    private val boundary = Regex("(?is)<h[1-6]\\b|</body\\s*>|<p\\b[^>]*\\bid=[\"']")
    private val marks = Regex("\\p{M}+")

    fun replaceLinks(html: String, source: File, root: File, blocks: MutableMap<String, HoursBlock>): String {
        val paragraphs = heading.findAll(html).toList()
        val result = StringBuilder()
        var cursor = 0
        for (index in 0 until paragraphs.lastIndex) {
            val title = paragraphs[index]
            if (!plain(title.value).equals("HIMNO", ignoreCase = true)) continue
            var end = title.range.last + 1
            val links = mutableListOf<MatchResult>()
            for (paragraph in paragraphs.subList(index + 1, paragraphs.size)) {
                if (html.substring(end, paragraph.range.first).isNotBlank()) break
                val found = link.findAll(paragraph.value).toList()
                val remainder = plain(link.replace(paragraph.value, ""))
                if (found.isEmpty() || gap.replace(remainder, "").isNotEmpty()) break
                links += found
                end = paragraph.range.last + 1
            }
            if (links.isEmpty()) continue

            val alternatives = links.map { match ->
                read(source, root, match.groupValues[1], plain(match.groupValues[2]))
            }
            if (alternatives.any { it == null }) continue
            val hymns = alternatives.filterNotNull().distinctBy { it.title }
            val token = "ministerium-hymn-choice-${blocks.size}"
            blocks[token] = HoursBlock(HoursBlockType.HYMN, "Himno", "", hymns = hymns)
            result.append(html, cursor, title.range.first).append("<p>").append(token).append("</p>")
            cursor = end
        }
        return result.append(html, cursor, html.length).toString()
    }

    private fun read(source: File, root: File, href: String, title: String): HoursHymn? = runCatching {
        val target = source.toURI().resolve(href)
        val id = target.fragment ?: return null
        if (target.scheme != "file" || id.isBlank() || title.isBlank()) return null
        val file = File(URI("file", null, target.path, null)).canonicalFile
        if (!file.path.startsWith(root.canonicalPath + File.separator)) return null
        val html = file.readText(Charsets.UTF_8)
        val anchor = Regex("(?is)<p\\b[^>]*\\bid=[\"']${Regex.escape(id)}[\"'][^>]*>").find(html)
            ?: return null
        val end = boundary.find(html, anchor.range.last + 1)?.range?.first ?: return null
        val verses = stanza.findAll(html, anchor.range.first)
            .takeWhile { it.range.first < end }
            .map { plain(it.groupValues[1]) }
            .takeWhile { !it.equals("O bien:", ignoreCase = true) }
            .filter { it.isNotBlank() }
            .toList()
        val firstLine = verses.firstOrNull()?.substringBefore('\n') ?: return null
        if (!normalized(firstLine).startsWith(normalized(title))) return null
        val body = verses.joinToString("\n\n")
        if (body.lines().count { it.isNotBlank() } < 2) return null
        HoursHymn(title, body)
    }.getOrNull()

    private fun plain(html: String) = Html.fromHtml(html)
        .toString().replace('\u00a0', ' ').trim()

    private fun normalized(text: String) = marks.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "")
        .trim().trimEnd(',', '.', ':', ';').lowercase(java.util.Locale.ROOT)
}
