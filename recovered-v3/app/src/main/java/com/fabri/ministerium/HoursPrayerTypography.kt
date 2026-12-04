package com.fabri.ministerium

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan

/** Presentation rules for liturgical text, preserving all source characters. */
internal object HoursPrayerTypography {
    private val rubricMarks = Regex("(?m)^[ \\t]*(?:[℣℟]\\.?|[†‡]|[VR]\\.|Ant\\.)(?=[.\\s]|$)")
    private val responses = Regex("(?m)^[ \\t]*(?:℟\\.?|R\\.)[ \\t]+([^\\n]+)")
    private val citations = Regex(
        "(?m)^[ \\t]*\\((?:(?:Cf|Cfr)\\.\\s+)?(?:[1-3]\\s*)?[\\p{L}]{1,4}\\s+\\d+[, :]\\s*\\d[\\d ,.;\\p{L}–-]*\\)[ \\t]*$"
    )

    @JvmStatic
    fun title(block: HoursBlock): String {
        if (block.body.isNotBlank() && block.type == HoursBlockType.ANTIPHON &&
            block.title.equals("Antífona", ignoreCase = true)) return ""
        return block.title
    }

    @JvmStatic
    fun format(body: String, type: HoursBlockType, rubric: Int, muted: Int): CharSequence {
        val result = SpannableString(body)
        if (body.isEmpty()) return result
        fun style(start: Int, end: Int, color: Int, face: Int) {
            result.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            result.setSpan(StyleSpan(face), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        when (type) {
            HoursBlockType.RUBRIC, HoursBlockType.ANTIPHON, HoursBlockType.GOSPEL_ANTIPHON ->
                style(0, body.length, rubric, Typeface.ITALIC)
            HoursBlockType.REFERENCE -> style(0, body.length, muted, Typeface.ITALIC)
            else -> {
                rubricMarks.findAll(body).forEach { style(it.range.first, it.range.last + 1, rubric, Typeface.BOLD) }
                responses.findAll(body).forEach { match ->
                    match.groups[1]?.range?.let { range ->
                        result.setSpan(StyleSpan(Typeface.BOLD), range.first, range.last + 1,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
                citations.findAll(body).forEach { style(it.range.first, it.range.last + 1, muted, Typeface.ITALIC) }
            }
        }
        return result
    }
}
