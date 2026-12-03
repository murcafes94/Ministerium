package com.fabri.ministerium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

internal object HoursEditorialSections {
    fun read(context: Context, asset: String, raw: String, paragraphs: JSONArray): List<HoursBlock>? {
        return runCatching {
            val index = context.assets.open("ministerium-tex/horas.json")
                .bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
            require(index.getInt("schema") == 1)
            val office = index.getJSONObject("offices").optJSONObject(asset) ?: return null
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 0xff) }
            require(office.getString("sha256") == digest && office.getInt("count") == paragraphs.length())
            val sections = office.getJSONArray("sections")
            var previous = 0
            val used = mutableSetOf<String>()
            val blocks = (0 until sections.length()).map { index ->
                val section = sections.getJSONObject(index)
                val start = section.getInt("start")
                val end = section.getInt("end")
                val id = section.getString("id")
                require(start == previous && end > start && end <= paragraphs.length() && used.add(id))
                previous = end
                val body = (start until end).joinToString("\n\n") { paragraphs.getString(it) }
                HoursBlock(HoursBlockType.valueOf(section.getString("role")), "", body, id)
            }
            require(previous == paragraphs.length())
            blocks
        }.getOrNull()
    }
}
