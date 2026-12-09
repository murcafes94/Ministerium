package com.fabri.ministerium

/**
 * Composes one native Hours document from already-parsed liturgical sources.
 * Every source remains explicit: temporal, proper and (only when resolved by the
 * santoral entry or chosen by the user) common. No neighbouring celebration is
 * ever used as an implicit fallback.
 */
object HoursV5Composition {
    @JvmStatic
    fun compose(
        hourKey: String?,
        rank: String?,
        temporal: HoursNativeDocument?,
        proper: HoursNativeDocument?,
        common: HoursNativeDocument?
    ): HoursNativeDocument {
        val key = hourKey.orEmpty()
        val normalizedRank = rank.orEmpty()
        val hasProper = proper != null && proper.blocks.isNotEmpty()
        val hasCommon = common != null && common.blocks.isNotEmpty()
        val hasTemporal = temporal != null && temporal.blocks.isNotEmpty()

        if (key == "office") {
            return composeOfficeOfReadings(normalizedRank, temporal, proper, common)
        }
        if (key == "invitatory") {
            return composeInvitatory(temporal, proper, common)
        }
        if (key == "terce" || key == "sext" || key == "none") {
            return composeIntermediateHour(key, normalizedRank, temporal, proper, common)
        }

        if (!hasProper && !hasCommon) return if (normalizedRank in setOf("F", "S")) empty(key) else temporal ?: empty(key)

        if (normalizedRank == "F" || normalizedRank == "S") {
            return when {
                hasCommon && hasProper -> overlay(common!!, proper!!, key, allowPsalmody = true)
                hasProper -> proper!!
                hasCommon -> common!!
                else -> empty(key)
            }
        }

        if (normalizedRank == "M" || normalizedRank == "m" || normalizedRank == "m*") {
            if (!hasTemporal) return when {
                hasProper -> proper!!
                hasCommon -> common!!
                else -> empty(key)
            }
            return composeMemory(key, temporal!!, proper, common)
        }

        return when {
            hasProper -> proper!!
            hasCommon -> common!!
            hasTemporal -> temporal!!
            else -> empty(key)
        }
    }

    @JvmStatic
    fun compose(
        hourKey: String?,
        rank: String?,
        temporal: HoursNativeDocument?,
        proper: HoursNativeDocument?
    ): HoursNativeDocument = compose(hourKey, rank, temporal, proper, null)

    /**
     * Invitatory keeps its psalm/invitatory body from the resolved temporal source.
     * A saint or explicit common may replace only the invitatory antiphon. This
     * prevents a proper entry from dragging an unrelated psalmody or neighbouring
     * celebration into the beginning of the office.
     */
    private fun composeInvitatory(
        temporal: HoursNativeDocument?,
        proper: HoursNativeDocument?,
        common: HoursNativeDocument?
    ): HoursNativeDocument {
        val hasTemporal = temporal != null && temporal.blocks.isNotEmpty()
        val hasProper = proper != null && proper.blocks.isNotEmpty()
        val hasCommon = common != null && common.blocks.isNotEmpty()

        if (!hasTemporal) {
            return when {
                hasProper -> proper!!
                hasCommon -> common!!
                else -> empty("invitatory")
            }
        }
        if (!hasProper && !hasCommon) return temporal!!

        val source = listOfNotNull(proper, common).firstOrNull { document ->
            document.blocks.any { it.type == HoursBlockType.ANTIPHON && it.body.isNotBlank() }
        } ?: return temporal!!
        val antiphon = source.blocks.first { it.type == HoursBlockType.ANTIPHON && it.body.isNotBlank() }

        val result = temporal!!.blocks.toMutableList()
        val index = result.indexOfFirst { it.type == HoursBlockType.ANTIPHON }
        if (index >= 0) {
            result[index] = antiphon
        } else {
            result.add(0, antiphon)
        }
        val title = source.title.takeIf { it.isNotBlank() } ?: temporal.title
        return HoursNativeDocument(title, result)
    }

    /**
     * Tercia, Sexta and Nona use a strict source policy:
     * - memorials retain the feria psalmody and may replace only reading/prayer;
     * - feasts/solemnities use their verified proper or explicitly selected common;
     * - an incomplete major celebration is never silently repaired from the feria.
     */
    private fun composeIntermediateHour(
        hourKey: String,
        rank: String,
        temporal: HoursNativeDocument?,
        proper: HoursNativeDocument?,
        common: HoursNativeDocument?
    ): HoursNativeDocument {
        val hasTemporal = temporal != null && temporal.blocks.isNotEmpty()
        val hasProper = proper != null && proper.blocks.isNotEmpty()
        val hasCommon = common != null && common.blocks.isNotEmpty()

        if (rank == "F" || rank == "S") {
            return when {
                hasProper && hasCommon -> overlay(common!!, proper!!, hourKey, allowPsalmody = true)
                hasProper -> proper!!
                hasCommon -> common!!
                else -> empty(hourKey)
            }
        }

        if (rank == "M" || rank == "m" || rank == "m*") {
            if (!hasTemporal) {
                return when {
                    hasProper -> proper!!
                    hasCommon -> common!!
                    else -> empty(hourKey)
                }
            }
            val result = temporal!!.blocks.toMutableList()
            val sourceReading = proper?.blocks?.firstOrNull { it.type == HoursBlockType.READING }
                ?: common?.blocks?.firstOrNull { it.type == HoursBlockType.READING }
            val sourceResponsory = proper?.blocks?.firstOrNull { it.type == HoursBlockType.RESPONSORY }
                ?: common?.blocks?.firstOrNull { it.type == HoursBlockType.RESPONSORY }
            val sourcePrayer = proper?.blocks?.lastOrNull { it.type == HoursBlockType.PRAYER }
                ?: common?.blocks?.lastOrNull { it.type == HoursBlockType.PRAYER }

            replaceFirst(result, HoursBlockType.READING, sourceReading)
            replaceFirst(result, HoursBlockType.RESPONSORY, sourceResponsory)
            replaceFirst(result, HoursBlockType.PRAYER, sourcePrayer)

            val title = proper?.title?.takeIf { it.isNotBlank() }
                ?: common?.title?.takeIf { it.isNotBlank() }
                ?: temporal.title
            return HoursNativeDocument(title, result)
        }

        return when {
            hasProper -> proper!!
            hasCommon -> common!!
            hasTemporal -> temporal!!
            else -> empty(hourKey)
        }
    }

    /**
     * Office of Readings has a stricter contract than the other hours:
     * - memorial: first reading + first responsory remain temporal;
     * - second reading + its responsory come from the selected saint when present;
     * - prayer comes from the proper first, explicit common second;
     * - a feast/solemnity never borrows an incomplete reading cycle from the feria.
     */
    private fun composeOfficeOfReadings(
        rank: String,
        temporal: HoursNativeDocument?,
        proper: HoursNativeDocument?,
        common: HoursNativeDocument?
    ): HoursNativeDocument {
        val hasTemporal = temporal != null && temporal.blocks.isNotEmpty()
        val hasProper = proper != null && proper.blocks.isNotEmpty()
        val hasCommon = common != null && common.blocks.isNotEmpty()
        if (!hasProper && !hasCommon) return if (rank in setOf("F", "S")) empty("office") else temporal ?: empty("office")

        if (rank == "F" || rank == "S") {
            return when {
                hasProper && completeOfficeCycle(proper!!) -> proper
                hasCommon && hasProper -> overlayOfficeCommon(common!!, proper!!)
                hasCommon -> common!!
                hasProper -> proper!!
                else -> empty("office")
            }
        }

        if (rank != "M" && rank != "m" && rank != "m*") {
            return when {
                hasProper -> proper!!
                hasCommon -> common!!
                hasTemporal -> temporal!!
                else -> empty("office")
            }
        }

        if (!hasTemporal) return when {
            hasProper -> proper!!
            hasCommon -> common!!
            else -> empty("office")
        }

        val temporalBlocks = temporal!!.blocks.toMutableList()
        val second = HoursBlockType.SECOND_READING
        val pair = readingPair(proper, second) ?: readingPair(common, second)
        replaceReadingPair(temporalBlocks, second, pair)

        replaceFirst(temporalBlocks, HoursBlockType.HYMN,
            proper?.blocks?.firstOrNull { it.type == HoursBlockType.HYMN }
                ?: common?.blocks?.firstOrNull { it.type == HoursBlockType.HYMN })
        replaceFirst(temporalBlocks, HoursBlockType.PRAYER,
            proper?.blocks?.lastOrNull { it.type == HoursBlockType.PRAYER }
                ?: common?.blocks?.lastOrNull { it.type == HoursBlockType.PRAYER })

        val title = proper?.title?.takeIf { it.isNotBlank() }
            ?: common?.title?.takeIf { it.isNotBlank() }
            ?: temporal.title
        return HoursNativeDocument(title, temporalBlocks)
    }

    private fun completeOfficeCycle(document: HoursNativeDocument): Boolean {
        return readingPair(document, HoursBlockType.FIRST_READING) != null &&
            readingPair(document, HoursBlockType.SECOND_READING) != null
    }

    private fun readingIndex(blocks: List<HoursBlock>, type: HoursBlockType): Int {
        val explicit = blocks.indexOfFirst { it.type == type }
        if (explicit >= 0) return explicit
        if (type != HoursBlockType.SECOND_READING) return -1
        val generic = blocks.indices.filter { blocks[it].type == HoursBlockType.READING }
        return generic.lastOrNull()?.takeIf {
            generic.size >= 2 || blocks.any { block -> block.type == HoursBlockType.FIRST_READING }
        } ?: -1
    }

    private fun responsoryIndex(blocks: List<HoursBlock>, reading: Int): Int {
        for (index in reading + 1 until blocks.size) {
            when (blocks[index].type) {
                HoursBlockType.RESPONSORY -> return index
                HoursBlockType.FIRST_READING, HoursBlockType.SECOND_READING,
                HoursBlockType.READING, HoursBlockType.PRAYER -> return -1
                else -> Unit
            }
        }
        return -1
    }

    private fun readingPair(document: HoursNativeDocument?, type: HoursBlockType): Pair<HoursBlock, HoursBlock>? {
        val blocks = document?.blocks ?: return null
        val reading = readingIndex(blocks, type)
        if (reading < 0 || blocks[reading].body.isBlank()) return null
        val response = responsoryIndex(blocks, reading)
        if (response < 0 || blocks[response].body.isBlank()) return null
        return blocks[reading] to blocks[response]
    }

    private fun replaceReadingPair(
        blocks: MutableList<HoursBlock>, type: HoursBlockType, pair: Pair<HoursBlock, HoursBlock>?
    ) {
        if (pair == null) return
        val reading = readingIndex(blocks, type)
        if (reading < 0) return
        val response = responsoryIndex(blocks, reading)
        blocks[reading] = pair.first.copy(type = type)
        if (response >= 0) blocks[response] = pair.second
        else blocks.add(reading + 1, pair.second)
    }

    private fun overlayOfficeCommon(
        common: HoursNativeDocument,
        proper: HoursNativeDocument
    ): HoursNativeDocument {
        val result = common.blocks.toMutableList()
        replaceFirst(result, HoursBlockType.HYMN,
            proper.blocks.firstOrNull { it.type == HoursBlockType.HYMN })
        for (type in listOf(HoursBlockType.FIRST_READING, HoursBlockType.SECOND_READING)) {
            replaceReadingPair(result, type, readingPair(proper, type))
        }
        replaceFirst(result, HoursBlockType.PRAYER,
            proper.blocks.lastOrNull { it.type == HoursBlockType.PRAYER })
        return HoursNativeDocument(proper.title.ifBlank { common.title }, result)
    }

    private fun replaceFirst(
        blocks: MutableList<HoursBlock>,
        type: HoursBlockType,
        replacement: HoursBlock?
    ) {
        if (replacement == null) return
        val index = blocks.indexOfFirst { it.type == type }
        if (index >= 0) blocks[index] = replacement
    }

    private fun composeMemory(
        hourKey: String,
        temporal: HoursNativeDocument,
        proper: HoursNativeDocument?,
        common: HoursNativeDocument?
    ): HoursNativeDocument {
        val properBlocks = proper?.blocks.orEmpty()
        val commonBlocks = common?.blocks.orEmpty()
        val properHasPsalmody = properBlocks.any { it.type == HoursBlockType.PSALMODY }
        val replaceable = linkedSetOf(
            HoursBlockType.HYMN,
            HoursBlockType.GOSPEL_ANTIPHON,
            HoursBlockType.READING,
            HoursBlockType.FIRST_READING,
            HoursBlockType.SECOND_READING,
            HoursBlockType.RESPONSORY,
            HoursBlockType.CANTICLE,
            HoursBlockType.INTERCESSIONS,
            HoursBlockType.PRAYER
        )
        val properByType = properBlocks.groupBy { it.type }
        val commonByType = commonBlocks.groupBy { it.type }
        val result = mutableListOf<HoursBlock>()
        val used = mutableSetOf<HoursBlockType>()

        fun replacement(type: HoursBlockType): List<HoursBlock> {
            val fromProper = properByType[type].orEmpty()
            if (fromProper.isNotEmpty()) return fromProper
            return commonByType[type].orEmpty()
        }

        temporal.blocks.forEach { block ->
            when {
                block.type == HoursBlockType.PSALMODY && properHasPsalmody -> {
                    if (used.add(HoursBlockType.PSALMODY)) {
                        result += properByType[HoursBlockType.PSALMODY].orEmpty()
                    }
                }
                block.type in replaceable && replacement(block.type).isNotEmpty() -> {
                    if (used.add(block.type)) result += replacement(block.type)
                }
                else -> result += block
            }
        }

        replaceable.forEach { type ->
            if (type !in used && temporal.blocks.none { it.type == type }) {
                result += replacement(type)
            }
        }

        val preferredTitle = proper?.title?.takeIf { it.isNotBlank() }
            ?: common?.title?.takeIf { it.isNotBlank() }
            ?: temporal.title.takeIf { it.isNotBlank() }
            ?: hourKey
        return HoursNativeDocument(preferredTitle, result)
    }

    private fun overlay(
        base: HoursNativeDocument,
        proper: HoursNativeDocument,
        hourKey: String,
        allowPsalmody: Boolean
    ): HoursNativeDocument {
        val replaceable = mutableSetOf(
            HoursBlockType.HYMN,
            HoursBlockType.ANTIPHON,
            HoursBlockType.GOSPEL_ANTIPHON,
            HoursBlockType.READING,
            HoursBlockType.FIRST_READING,
            HoursBlockType.SECOND_READING,
            HoursBlockType.RESPONSORY,
            HoursBlockType.CANTICLE,
            HoursBlockType.INTERCESSIONS,
            HoursBlockType.PRAYER
        )
        if (allowPsalmody) replaceable += HoursBlockType.PSALMODY
        val properByType = proper.blocks.groupBy { it.type }
        val used = mutableSetOf<HoursBlockType>()
        val result = mutableListOf<HoursBlock>()

        base.blocks.forEach { block ->
            val replacement = properByType[block.type].orEmpty()
            if (block.type in replaceable && replacement.isNotEmpty()) {
                if (used.add(block.type)) result += replacement
            } else result += block
        }
        replaceable.forEach { type ->
            if (type !in used && base.blocks.none { it.type == type }) {
                result += properByType[type].orEmpty()
            }
        }
        return HoursNativeDocument(
            proper.title.ifBlank { base.title.ifBlank { hourKey } },
            result
        )
    }

    private fun empty(hourKey: String) = HoursNativeDocument(
        hourKey.ifBlank { "Liturgia de las Horas" },
        emptyList()
    )
}
