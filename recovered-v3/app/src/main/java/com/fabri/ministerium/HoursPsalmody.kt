package com.fabri.ministerium

/** Keeps source blocks and their anchors intact inside each antiphon/psalm unit. */
internal object HoursPsalmody {
    private val number = Regex("(?i)^Salmo\\s+(\\d+)\\b")
    private val canticle = Regex("(?i)^Cántico(?:\\s|:|$)")
    private val antiphonPrefix = Regex("(?i)^Ant(?:ífona)?[.:]?(?:\\s+[1-3])?[.:]?\\s+")

    data class Unit(val range: IntRange, val heading: Int, val psalm: Int?, val doxology: Int?) {
        val idPart get() = psalm?.let { "salmo.$it" } ?: "cantico"
    }

    private fun firstLine(block: HoursBlock) =
        block.title.ifBlank { block.body }.lineSequence().firstOrNull().orEmpty().trim()

    private fun antiphon(block: HoursBlock): String? =
        block.body.trim().replaceFirst(antiphonPrefix, "").replace(Regex("\\s+"), " ")
            .takeIf { block.type == HoursBlockType.ANTIPHON && it.isNotBlank() }

    fun units(blocks: List<HoursBlock>): List<Unit> {
        val result = mutableListOf<Unit>()
        var index = 0
        while (index + 2 < blocks.size) {
            val opening = antiphon(blocks[index])
            val heading = blocks[index + 1]
            val label = firstLine(heading)
            val psalm = number.find(label)?.groupValues?.get(1)?.toIntOrNull()
            if (opening == null || (psalm == null && !canticle.containsMatchIn(label)) ||
                heading.type !in setOf(HoursBlockType.PSALMODY, HoursBlockType.CANTICLE)) {
                index++
                continue
            }
            var end = index + 2
            var doxology: Int? = null
            while (end < blocks.size && blocks[end].type in setOf(
                    HoursBlockType.TEXT, HoursBlockType.HEADING, HoursBlockType.REFERENCE, HoursBlockType.RUBRIC)) {
                if (blocks[end].body.trimStart().startsWith("Gloria al Padre", true)) doxology = end
                end++
            }
            if (end < blocks.size && antiphon(blocks[end]) == opening && end > index + 2) {
                result += Unit(index..end, index + 1, psalm, doxology)
                index = end + 1
            } else index++
        }
        return result
    }

    fun replaceAtLauds(document: HoursNativeDocument, selected: Int, form: HoursInvitatory.Form): HoursNativeDocument {
        if (selected !in setOf(99, 66, 23)) return document
        val blocks = document.blocks
        val hymn = blocks.indexOfFirst { it.type == HoursBlockType.HYMN }
        val candidates = units(blocks).filter { it.heading > hymn && it.psalm == selected }
        val match = candidates.singleOrNull() ?: return document
        val replacement = form.blocks(94, false).drop(2).dropLast(1).map { block ->
            block.copy(sectionId = "horas.laudes.sustitucion.$selected.${block.sectionId.ifBlank { "titulo" }}")
        }
        return document.copy(blocks = blocks.take(match.heading) + replacement + blocks.drop(match.range.last))
    }

    fun canReplaceAtLauds(document: HoursNativeDocument?, number: Int): Boolean {
        val blocks = document?.blocks ?: return false
        val hymn = blocks.indexOfFirst { it.type == HoursBlockType.HYMN }
        return units(blocks).count { it.heading > hymn && it.psalm == number } == 1
    }
}
