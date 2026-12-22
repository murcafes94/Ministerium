package com.fabri.ministerium

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan

/** Presentation rules for liturgical text, preserving all source characters. */
internal object HoursPrayerTypography {
    private val rubricMarks = Regex("(?m)^[ \\t]*(?:[℣℟]\\.?|[†‡]|[VR]\\.|Ant\\.?)(?=[.\\s]|$)")
    private val responses = Regex("(?m)^[ \\t]*(?:℟\\.?|R\\.)[ \\t]+([^\\n]+)")
    private val citations = Regex(
        "(?m)^[ \\t]*\\((?:(?:Cf|Cfr)\\.\\s+)?(?:[1-3]\\s*)?[\\p{L}]{1,4}\\s+\\d+[, :]\\s*\\d[\\d ,.;\\p{L}–-]*\\)[ \\t]*$"
    )

    @JvmStatic
    fun title(block: HoursBlock): String {
        if (block.body.isNotBlank() && block.type == HoursBlockType.ANTIPHON &&
            block.title.equals("Antífona", ignoreCase = true)) return ""
        if (block.type == HoursBlockType.CANTICLE &&
            block.body.lineSequence().firstOrNull()?.trim()?.lowercase() in
                setOf("benedictus", "magníficat", "magnificat", "nunc dimittis")) return ""
        return block.title
    }

    @JvmStatic
    @JvmOverloads
    fun format(body: String, type: HoursBlockType, rubric: Int, muted: Int,
               editorial: HoursPhrase.Role? = null): CharSequence {
        val result = SpannableString(body)
        if (body.isEmpty()) return result
        fun style(start: Int, end: Int, color: Int, face: Int) {
            result.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            result.setSpan(StyleSpan(face), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val parts = HoursPhrase.roles(body, type) +
            listOfNotNull(editorial?.let { HoursPhrase.Part(0, body.length, it) })
        if (type == HoursBlockType.REFERENCE || editorial == HoursPhrase.Role.SENTENCE) {
            result.setSpan(android.text.style.AlignmentSpan.Standard(android.text.Layout.Alignment.ALIGN_OPPOSITE),
                0, body.length, Spanned.SPAN_PARAGRAPH)
            result.setSpan(android.text.style.RelativeSizeSpan(.85f), 0, body.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (editorial == HoursPhrase.Role.SENTENCE && type != HoursBlockType.REFERENCE)
                style(0, body.length, muted, Typeface.ITALIC)
        }
        for (part in parts) {
            result.setSpan(android.text.Annotation("liturgical-role", part.role.name),
                part.start, part.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            when (part.role) {
                HoursPhrase.Role.PSALM_TITLE -> {
                    result.setSpan(android.text.style.AlignmentSpan.Standard(android.text.Layout.Alignment.ALIGN_CENTER),
                        part.start, part.end, Spanned.SPAN_PARAGRAPH)
                    style(part.start, part.end, rubric, Typeface.NORMAL)
                }
                HoursPhrase.Role.RUBRIC -> style(part.start, part.end, rubric, Typeface.ITALIC)
                HoursPhrase.Role.SUNG_RESPONSE, HoursPhrase.Role.FINAL_RESPONSE,
                HoursPhrase.Role.COMMON_RESPONSE -> {
                    result.setSpan(StyleSpan(if (part.role == HoursPhrase.Role.SUNG_RESPONSE)
                        Typeface.ITALIC else Typeface.BOLD), part.start, part.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                else -> Unit
            }
            if (part.role == HoursPhrase.Role.SUNG_RESPONSE &&
                body.substring(part.start, part.end).trim() == "(R Aleluya.") {
                result.setSpan(PrintedResponse(), part.start, part.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        if (type == HoursBlockType.CANTICLE) {
            val first = body.lineSequence().firstOrNull().orEmpty().trim()
            if (first.lowercase() in setOf("benedictus", "magníficat", "magnificat", "nunc dimittis")) {
                val end = body.indexOf('\n').let { if(it < 0) body.length else it + 1 }
                result.setSpan(android.text.style.AlignmentSpan.Standard(android.text.Layout.Alignment.ALIGN_CENTER),
                    0, end, Spanned.SPAN_PARAGRAPH)
                result.setSpan(StyleSpan(Typeface.BOLD),0,first.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        when (type) {
            HoursBlockType.RUBRIC -> style(0, body.length, rubric, Typeface.ITALIC)
            HoursBlockType.ANTIPHON, HoursBlockType.GOSPEL_ANTIPHON ->
                rubricMarks.findAll(body).forEach { style(it.range.first, it.range.last + 1, rubric, Typeface.BOLD) }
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
    // A display-only editorial correction preserves the underlying selection offsets.
    private class PrintedResponse : android.text.style.ReplacementSpan() {
        private val corrected = "(R. Aleluya.)"
        override fun getSize(paint: android.graphics.Paint, text: CharSequence, start: Int, end: Int,
                             fm: android.graphics.Paint.FontMetricsInt?): Int =
            kotlin.math.ceil(paint.measureText(corrected)).toInt()

        override fun draw(canvas: android.graphics.Canvas, text: CharSequence, start: Int, end: Int,
                          x: Float, top: Int, y: Int, bottom: Int, paint: android.graphics.Paint) {
            canvas.drawText(corrected, x, y.toFloat(), paint)
        }
    }

    fun poetryAfter(type: HoursBlockType, previous: Boolean): Boolean = when(type) {
        HoursBlockType.PSALMODY, HoursBlockType.CANTICLE -> true
        HoursBlockType.HYMN, HoursBlockType.READING, HoursBlockType.FIRST_READING,
        HoursBlockType.SECOND_READING, HoursBlockType.RESPONSORY, HoursBlockType.INTERCESSIONS,
        HoursBlockType.PRAYER, HoursBlockType.BLESSING -> false
        else -> previous
    }
    fun verseBody(type: HoursBlockType, poetry: Boolean, grouped: Boolean,
                  editorial: HoursPhrase.Role? = null) =
        editorial !in setOf(HoursPhrase.Role.SENTENCE, HoursPhrase.Role.PSALM_TITLE, HoursPhrase.Role.RUBRIC) &&
            ((type == HoursBlockType.TEXT && (poetry || grouped)) ||
                type in setOf(HoursBlockType.CANTICLE, HoursBlockType.HYMN))

    fun spacing(context: android.content.Context, source: CharSequence, verse: Boolean,
                editorial: HoursPhrase.Role? = null): CharSequence {
        val result = SpannableString(source)
        val text = source.toString()
        val before = NativeUi.dp(context, ReaderPreferences.spacing(context, ReaderPreferences.Space.BEFORE))
        val after = NativeUi.dp(context, ReaderPreferences.spacing(context, ReaderPreferences.Space.AFTER))
        val stanza = NativeUi.dp(context, ReaderPreferences.spacing(context, ReaderPreferences.Space.STANZA))
        val separators = Regex(if (verse) "\\n{2,}" else "\\n+")
        var start = 0
        fun paragraph(end: Int) {
            if (end > start) {
                result.setSpan(ParagraphSpace(start, end, if (verse) 0 else before,
                    if (verse) stanza else after), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (verse && text.substring(start,end).contains('\n'))
                    result.setSpan(VerseMargin(NativeUi.dp(context,16)),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        separators.findAll(text).forEach {
            paragraph(it.range.first)
            start = it.range.last + 1
        }
        paragraph(text.length)
        if (editorial == HoursPhrase.Role.PETITION_CONTINUATION)
            result.setSpan(ContinuationMargin(NativeUi.dp(context,18)),0,result.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return result
    }

    private class VerseMargin(private val indent: Int) : android.text.style.LeadingMarginSpan.LeadingMarginSpan2 {
        override fun getLeadingMargin(first: Boolean) = if (first) 0 else indent
        override fun getLeadingMarginLineCount() = 1
        override fun drawLeadingMargin(c: android.graphics.Canvas,p: android.graphics.Paint,x: Int,dir: Int,
            top: Int,baseline: Int,bottom: Int,text: CharSequence,start: Int,end: Int,first: Boolean,layout: android.text.Layout) {}
    }
    private class ContinuationMargin(private val indent: Int) : android.text.style.LeadingMarginSpan {
        override fun getLeadingMargin(first: Boolean) = indent
        override fun drawLeadingMargin(c: android.graphics.Canvas,p: android.graphics.Paint,x: Int,dir: Int,
            top: Int,baseline: Int,bottom: Int,text: CharSequence,start: Int,end: Int,first: Boolean,layout: android.text.Layout) {
            if(start == 0)c.drawText("—",x.toFloat(),baseline.toFloat(),p)
        }
    }
    private class ParagraphSpace(val first: Int, val last: Int, val before: Int, val after: Int) :
        android.text.style.LineHeightSpan {
        override fun chooseHeight(text: CharSequence, start: Int, end: Int, spanstartv: Int, v: Int,
                                  fm: android.graphics.Paint.FontMetricsInt) {
            if (start <= first) { fm.ascent -= before; fm.top -= before }
            if (end >= last) { fm.descent += after; fm.bottom += after }
        }
    }
}
